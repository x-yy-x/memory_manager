/**
 * 程序入口。
 * 解析命令行参数，执行模拟，输出结果到控制台和 JSON 文件。
 *
 * 用法：
 *   java Main --algorithm fifo --seed 42          单算法运行
 *   java Main --compare --seed 42                 对比模式（FIFO + LRU）
 *   java Main --algorithm lru --seed 123 \         自定义参数
 *              --instructions 320 --per-page 10 --frames 4
 *   java Main --serve                             启动 HTTP 服务
 *   java Main --serve --port 8080                 指定端口启动服务
 */
public class Main {
    public static void main(String[] args) {
        Config config = Config.parseArgs(args);

        if (config.serve) {
            startServer(config);
        } else if (config.compare) {
            runComparison(config);
        } else {
            runSingle(config);
        }
    }

    /** 启动 HTTP 服务模式 */
    private static void startServer(Config config) {
        try {
            SimpleHttpServer.start(config.serverPort);
        } catch (Exception e) {
            System.err.println("[错误] 启动 HTTP 服务失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /** 单算法模式 */
    private static void runSingle(Config config) {
        SimulationResult result = Simulator.simulate(config);
        ConsolePrinter.print(result, config.verbose);
        JsonSerializer.toFile(result, "simulation-result.json");
    }

    /** 对比模式：同时运行 FIFO 和 LRU，分别输出文件 */
    private static void runComparison(Config config) {
        // FIFO
        Config fifoCfg = copyConfig(config, "fifo");
        SimulationResult fifoResult = Simulator.simulate(fifoCfg);
        JsonSerializer.toFile(fifoResult, "result-fifo.json");

        // LRU
        Config lruCfg = copyConfig(config, "lru");
        SimulationResult lruResult = Simulator.simulate(lruCfg);
        JsonSerializer.toFile(lruResult, "result-lru.json");

        // 输出对比摘要
        ConsolePrinter.printComparison(fifoResult, lruResult);
    }

    /** 复制配置并覆盖算法名 */
    private static Config copyConfig(Config src, String algorithm) {
        Config dst = new Config();
        dst.seed = src.seed;
        dst.algorithm = algorithm;
        dst.totalInstructions = src.totalInstructions;
        dst.instructionsPerPage = src.instructionsPerPage;
        dst.memoryFrameCount = src.memoryFrameCount;
        dst.verbose = src.verbose;
        return dst;
    }
}
