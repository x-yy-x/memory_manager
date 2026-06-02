import java.util.List;

/**
 * 控制台格式化输出。
 * 将模拟过程和结果以清晰的文本格式打印到终端。
 */
public class ConsolePrinter {

    private static final String SEPARATOR = "═══════════════════════════════════════════════════════════════════════════════";

    /**
     * 打印完整的模拟结果（含每步日志和统计摘要）。
     */
    public static void print(SimulationResult result, boolean verbose) {
        printHeader(result);

        if (verbose) {
            printSteps(result);
        }

        printSummary(result);
    }

    /** 打印头部标题和配置 */
    private static void printHeader(SimulationResult result) {
        System.out.println(SEPARATOR);
        System.out.println("  请求调页存储管理方式模拟");
        System.out.printf("  算法: %-6s        种子: %d%n", result.algorithm.toUpperCase(), result.seed);
        System.out.println(SEPARATOR);
        System.out.println();
    }

    /** 打印每步执行日志（需求文档 8.1 多行分步格式） */
    private static void printSteps(SimulationResult result) {
        List<SimulationStep> steps = result.steps;
        int total = steps.size();

        for (SimulationStep step : steps) {
            String srcLabel = formatSource(step.instruction.source);

            // 行1: 指令信息
            System.out.printf("[Step %3d/%d]  指令: %3d  |  页号: %2d  |  偏移: %d  |  来源: %s%n",
                    step.step, total,
                    step.instruction.instructionNumber,
                    step.pageNumber, step.pageOffset,
                    srcLabel);

            // 行2: 缺页/命中信息
            System.out.print("  → ");
            if (step.isPageFault) {
                System.out.print("缺页！");
                if (step.replacement != null) {
                    // 解析 "页X→页Y" 为更可读的格式
                    String rep = step.replacement.replace("→", " → ");
                    System.out.printf("内存已满，置换：%s（内存块 %d）", rep, step.memoryFrameNumber);
                } else {
                    System.out.printf("装入页%d 到内存块 %d", step.pageNumber, step.memoryFrameNumber);
                }
                System.out.println();
            } else {
                System.out.printf("命中！物理地址: %d（块%d × 10 + %d）%n",
                        step.physicalAddress, step.memoryFrameNumber, step.pageOffset);
            }

            // 行3: 内存块状态
            System.out.print("  内存块: [");
            for (int i = 0; i < step.memoryFrames.length; i++) {
                MemoryFrameSnapshot mf = step.memoryFrames[i];
                if (mf.pageNumber == -1) {
                    System.out.print("--");
                } else {
                    System.out.printf("%2d", mf.pageNumber);
                }
                if (i < step.memoryFrames.length - 1) System.out.print("] [");
            }
            System.out.println("]");

            // 行4: 缺页次数
            System.out.printf("  缺页次数: %d%n%n", step.pageFaultCount);
        }
    }

    /** 打印统计摘要 */
    public static void printSummary(SimulationResult result) {
        System.out.println(SEPARATOR);
        System.out.println("  模拟完成！");
        System.out.printf("  算法: %-6s    种子: %d%n", result.algorithm.toUpperCase(), result.seed);
        System.out.printf("  总指令数: %d  缺页次数: %d  缺页率: %.2f%%%n",
                result.config.totalInstructions, result.totalPageFaults, result.pageFaultRate * 100);
        System.out.printf("  命中次数: %d  命中率: %.2f%%%n",
                result.config.totalInstructions - result.totalPageFaults, result.hitRate * 100);
        System.out.println(SEPARATOR);
    }

    /** 打印对比模式摘要 */
    public static void printComparison(SimulationResult fifoResult, SimulationResult lruResult) {
        System.out.println(SEPARATOR);
        System.out.println("  请求调页存储管理方式模拟 — 算法对比");
        System.out.printf("  随机种子: %d%n", fifoResult.seed);
        System.out.println(SEPARATOR);
        System.out.println();

        System.out.printf("  %-10s %10s %12s %12s%n", "算法", "缺页次数", "缺页率", "命中率");
        System.out.println("  " + "-".repeat(48));
        System.out.printf("  %-10s %10d %11.2f%% %11.2f%%%n",
                "FIFO", fifoResult.totalPageFaults, fifoResult.pageFaultRate * 100, fifoResult.hitRate * 100);
        System.out.printf("  %-10s %10d %11.2f%% %11.2f%%%n",
                "LRU", lruResult.totalPageFaults, lruResult.pageFaultRate * 100, lruResult.hitRate * 100);
        System.out.println();

        int diff = Math.abs(fifoResult.totalPageFaults - lruResult.totalPageFaults);
        if (diff == 0) {
            System.out.printf("  结论：两者表现相同，缺页均为 %d 次。%n", fifoResult.totalPageFaults);
        } else {
            String better = fifoResult.totalPageFaults < lruResult.totalPageFaults ? "FIFO" : "LRU";
            System.out.printf("  结论：%s 表现更好，少缺页 %d 次。%n", better, diff);
        }
        System.out.println(SEPARATOR);
    }

    private static String formatSource(String source) {
        switch (source) {
            case "start":      return "起始";
            case "sequential": return "顺序";
            case "frontJump":  return "前跳";
            case "backJump":   return "后跳";
            default:           return source;
        }
    }
}
