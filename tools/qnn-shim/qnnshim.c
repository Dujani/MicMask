/*
 * MicMask QNN HTP 后端垫片（原型，eval/ort-qnn-fusion）：ORT QNN EP 的 backend_path 指向本库，本库加载真正的 libQnnHtp.so，
 * 在其 QnnInterface_t 里把 graphCreate 换成包装函数，给每个新建的图追加 HTP 自定义图配置（例如
 * QNN_HTP_GRAPH_CONFIG_OPTION_ADVANCED_ACTIVATION_FUSION=15 置 false、HIGH_PRECISION_SIGMOID=16 置 true），再调用原函数。
 * 不复制 QnnInterface_t（其函数表长度随 QNN API 版本变化），而是 mprotect 后就地改 graphCreate 指针（函数表前 16 项在 QNN 2.x 中固定）。
 * 不包含高通头文件；只声明用到的少数类型。思路参考 zoompilot/jetlink android/qnn/htp_no_activation_fusion.c（MIT），代码为重写。
 * 配置：环境变量 MM_QNN_HTP_REAL（真库路径，缺省为本库同目录 libQnnHtp.so）；MM_QNN_GCFG（如 "15=0,16=1"）在每次 graphCreate 时读，
 * 不设则原样调用（同进程其他模型不受影响）。只在首次编译（graphCreate）时起作用，从 EP 上下文缓存加载不经过这里。
 */
#define _GNU_SOURCE
#include <dlfcn.h>
#include <pthread.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/mman.h>
#include <unistd.h>
#ifdef __ANDROID__
#include <android/log.h>
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "MicMaskQnnShim", __VA_ARGS__)
#else
#define LOGI(...) do { fprintf(stderr, "[qnnshim] " __VA_ARGS__); fputc('\n', stderr); } while (0)
#endif

typedef uint64_t Qnn_ErrorHandle_t;
typedef struct { uint32_t major, minor, patch; } Qnn_Version_t;
typedef struct { Qnn_Version_t coreApiVersion, backendApiVersion; } Qnn_ApiVersion_t;
typedef struct { uint32_t backendId; const char *providerName; Qnn_ApiVersion_t apiVersion; void *fns[16]; } QnnInterfaceHead_t;
typedef struct { uint32_t option; union { void *customConfig; uint64_t pad; }; } QnnGraph_Config_t;
typedef struct { uint32_t option; union { bool b; uint64_t pad[8]; }; } QnnHtpGraph_CustomConfig_t;
typedef Qnn_ErrorHandle_t (*GraphCreateFn)(void *, const char *, const QnnGraph_Config_t **, void **);
typedef Qnn_ErrorHandle_t (*GetProvidersFn)(const QnnInterfaceHead_t ***, uint32_t *);
#define IDX_GRAPH_CREATE 15
#define QNN_BACKEND_ID_HTP 6
#define QNN_GRAPH_CONFIG_OPTION_CUSTOM 0
#define MAXC 8

static pthread_once_t once = PTHREAD_ONCE_INIT;
static GetProvidersFn real_get = NULL;
static GraphCreateFn real_create = NULL;
static pthread_mutex_t mu = PTHREAD_MUTEX_INITIALIZER;

/* 每次 graphCreate 时读 MM_QNN_GCFG：同一进程里别的模型（HuBERT / RMVPE / 声码器）编译时不设它就不受影响。
 * 配置数组 QNN 只在 graphCreate 内读（inferred），为保险每次新分配且不释放（每次编译几十字节）。 */
static int parse(QnnHtpGraph_CustomConfig_t **custom_out, QnnGraph_Config_t **gcfg_out) {
  const char *spec = getenv("MM_QNN_GCFG");
  if (!spec || !*spec) return 0;
  QnnHtpGraph_CustomConfig_t *custom = calloc(MAXC, sizeof *custom);
  QnnGraph_Config_t *gcfg = calloc(MAXC, sizeof *gcfg);
  if (!custom || !gcfg) { free(custom); free(gcfg); return 0; }
  char buf[256]; strncpy(buf, spec, sizeof buf - 1); buf[sizeof buf - 1] = 0;
  int n = 0; char *save = NULL;
  for (char *t = strtok_r(buf, ",", &save); t && n < MAXC; t = strtok_r(NULL, ",", &save)) {
    unsigned opt; int val;
    if (sscanf(t, "%u=%d", &opt, &val) != 2) continue;
    custom[n].option = opt; custom[n].b = val != 0;
    gcfg[n].option = QNN_GRAPH_CONFIG_OPTION_CUSTOM; gcfg[n].customConfig = &custom[n];
    ++n;
  }
  *custom_out = custom; *gcfg_out = gcfg;
  return n;
}

static Qnn_ErrorHandle_t graph_create(void *ctx, const char *name, const QnnGraph_Config_t **orig, void **graph) {
  QnnHtpGraph_CustomConfig_t *custom = NULL; QnnGraph_Config_t *gcfg = NULL;
  pthread_mutex_lock(&mu); int ncfg = parse(&custom, &gcfg); pthread_mutex_unlock(&mu);
  if (ncfg == 0) return real_create(ctx, name, orig, graph);
  size_t n = 0;
  if (orig) while (n < 256 && orig[n]) ++n;
  const QnnGraph_Config_t **all = calloc(n + ncfg + 1, sizeof(*all));
  if (!all) return 1002;
  for (size_t i = 0; i < n; ++i) all[i] = orig[i];
  for (int i = 0; i < ncfg; ++i) { all[n + i] = &gcfg[i]; LOGI("graphCreate %s: + HTP custom option %u = %d", name ? name : "?", custom[i].option, custom[i].b); }
  Qnn_ErrorHandle_t st = real_create(ctx, name, all, graph);
  LOGI("graphCreate %s: status %llu", name ? name : "?", (unsigned long long)st);
  return st;
}

static void init(void) {
  char path[4096]; const char *real = getenv("MM_QNN_HTP_REAL");
  if (!real) {
    Dl_info di; if (dladdr((void *)init, &di) && di.dli_fname) {
      strncpy(path, di.dli_fname, sizeof path - 32); path[sizeof path - 32] = 0;
      char *s = strrchr(path, '/'); strcpy(s ? s + 1 : path, "libQnnHtp.so"); real = path;
    }
  }
  void *h = real ? dlopen(real, RTLD_NOW | RTLD_GLOBAL) : NULL;
  if (!h) { LOGI("dlopen real backend failed: %s", dlerror()); return; }
  real_get = (GetProvidersFn)dlsym(h, "QnnInterface_getProviders");
  LOGI("real backend %s, getProviders %p", real, (void *)real_get);
}

__attribute__((visibility("default"))) Qnn_ErrorHandle_t QnnInterface_getProviders(const QnnInterfaceHead_t ***providers, uint32_t *num) {
  pthread_once(&once, init);
  if (!real_get) return 1000;
  Qnn_ErrorHandle_t st = real_get(providers, num);
  if (st != 0 || !providers || !*providers) return st;
  long pg = sysconf(_SC_PAGESIZE);
  for (uint32_t i = 0; i < *num; ++i) {
    QnnInterfaceHead_t *p = (QnnInterfaceHead_t *)(*providers)[i];
    if (!p || p->backendId != QNN_BACKEND_ID_HTP || p->fns[IDX_GRAPH_CREATE] == (void *)graph_create) continue;
    uintptr_t a = (uintptr_t)&p->fns[IDX_GRAPH_CREATE] & ~(uintptr_t)(pg - 1);
    if (mprotect((void *)a, (size_t)pg, PROT_READ | PROT_WRITE) != 0) { LOGI("mprotect failed"); continue; }   /* 不恢复：页可能本来就是 .data 可写 */
    if (!real_create) real_create = (GraphCreateFn)p->fns[IDX_GRAPH_CREATE];
    p->fns[IDX_GRAPH_CREATE] = (void *)graph_create;
    LOGI("patched provider %s api %u.%u.%u", p->providerName ? p->providerName : "?", p->apiVersion.backendApiVersion.major,
         p->apiVersion.backendApiVersion.minor, p->apiVersion.backendApiVersion.patch);
  }
  return st;
}
