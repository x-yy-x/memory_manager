# 请求调页存储管理方式模拟

## 项目文档索引

| 文档 | 说明 |
|------|------|
| [需求文档.md](需求文档.md) | 完整需求规格：参数、数据结构、模拟流程、输出格式、可视化规则 |
| [项目1-2说明.md](项目1-2说明.md) | PPT 原始内容提炼，课程要求来源 |
| [启动说明.md](启动说明.md) | 三种运行方式：控制台、服务模式、前端独立部署 |

## 架构概述

```
Java 控制台程序（算法核心）
  ├── 输出模拟日志到控制台
  ├── 导出 JSON 文件（simulation-result.json / result-fifo.json / result-lru.json）
  └── HTTP 服务模式（--serve），提供 API + 前端静态文件

HTML + CSS + JS（前端可视化，三件套，零依赖）
  └── 自动检测服务模式（API）或文件模式（JSON）
      ├── 单算法视图（FIFO / LRU 切换 + 种子输入 + ▶ 运行）
      │   ├── FIFO：内存块按加载时间队列排列（loadTime ↑，最左最早加载）
      │   └── LRU：内存块按最近使用顺序排列（recencyTime ↓，最左最近使用）
      ├── 算法对比视图（FIFO vs LRU 同步步进）
      │   ├── 蓝实线(FIFO) + 红虚线(LRU) 区分两条趋势线
      │   └── 当前步缺页差值显示
      └── 缺页率变化折线图（Canvas）
```

## 关键约定

- 所有 Java 文件在默认包下，直接 `javac -d out src/*.java` 编译
- 核心算法（指令生成、地址转换、页面置换）为纯逻辑，不依赖 IO
- 置换算法实现 ReplacementAlgorithm 接口，可替换
- 控制台输出和 JSON 导出分离到独立模块
- 不允许使用额外依赖库（JSON 手动序列化）
- 前端纯三件套，无框架、无 npm 依赖
- FIFO 前端内存块展示按队列顺序（loadTime 升序），不按物理帧号
- LRU 前端内存块展示按最近使用顺序（recencyTime 降序），体现使用链
- 服务模式下前端通过 API 实时运行模拟，无需管理 JSON 文件

## 运行方式

```bash
# 编译
javac -d out src/*.java

# 推荐：启动 HTTP 服务（前端 + API）
java -cp out Main --serve
# http://localhost:3000

# 指定端口
java -cp out Main --serve --port 8080

# 单算法运行（生成 simulation-result.json）
java -cp out Main --algorithm fifo --seed 42

# 对比运行（生成 result-fifo.json + result-lru.json）
java -cp out Main --compare --seed 42

# 完整参数
java -cp out Main --algorithm lru --seed 123 --instructions 320 --per-page 10 --frames 4

# 静默模式（仅输出摘要）
java -cp out Main --algorithm fifo --seed 42 --quiet
```
