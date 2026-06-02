/**
 * 模拟配置类，包含所有可调参数。
 * 支持通过命令行参数覆盖默认值。
 */
public class Config {

    /** 总指令数 */
    public int totalInstructions = 320;

    /** 每页存放的指令数 */
    public int instructionsPerPage = 10;

    /** 内存块数 */
    public int memoryFrameCount = 4;

    /** 置换算法：fifo 或 lru */
    public String algorithm = "fifo";

    /** 随机种子，null 表示使用当前时间 */
    public Integer seed = null;

    /** 是否启用对比模式（同时运行 FIFO 和 LRU） */
    public boolean compare = false;

    /** 是否详细输出每一步 */
    public boolean verbose = true;

    /** 是否启动 HTTP 服务模式 */
    public boolean serve = false;

    /** HTTP 服务端口 */
    public int serverPort = 3000;

    public int getTotalPages() {
        return totalInstructions / instructionsPerPage;
    }

    /**
     * 解析命令行参数。
     * 支持：
     *   --algorithm / -a  算法名
     *   --seed / -s       随机种子
     *   --instructions    总指令数
     *   --per-page        每页指令数
     *   --frames          内存块数
     *   --compare / -c    对比模式
     *   --serve           启动 HTTP 服务
     *   --port            服务端口（需配合 --serve）
     *   --quiet / -q      静默模式（不输出每步日志）
     */
    public static Config parseArgs(String[] args) {
        Config config = new Config();
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--algorithm": case "-a":
                    config.algorithm = args[++i];
                    break;
                case "--seed": case "-s":
                    config.seed = Integer.parseInt(args[++i]);
                    break;
                case "--instructions":
                    config.totalInstructions = Integer.parseInt(args[++i]);
                    break;
                case "--per-page":
                    config.instructionsPerPage = Integer.parseInt(args[++i]);
                    break;
                case "--frames":
                    config.memoryFrameCount = Integer.parseInt(args[++i]);
                    break;
                case "--compare": case "-c":
                    config.compare = true;
                    break;
                case "--serve":
                    config.serve = true;
                    break;
                case "--port":
                    config.serverPort = Integer.parseInt(args[++i]);
                    break;
                case "--quiet": case "-q":
                    config.verbose = false;
                    break;
            }
        }
        return config;
    }
}
