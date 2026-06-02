import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 模拟主流程控制器。
 * 协调指令生成、地址转换、页表管理、内存块管理和页面置换算法，
 * 执行完整的请求调页模拟。
 */
public class Simulator {

    /**
     * 执行一次完整的请求调页模拟。
     * @param config 模拟配置
     * @return 完整的模拟结果
     */
    public static SimulationResult simulate(Config config) {
        // 确定种子
        int seed = config.seed != null ? config.seed : (int) System.currentTimeMillis();
        Random random = new Random(seed);

        // 1. 生成指令访问序列
        List<InstructionRecord> instructions = InstructionGenerator.generate(random, config.totalInstructions);

        // 2. 初始化页表和内存块
        PageTable pageTable = new PageTable(config.getTotalPages());
        MemoryFrame[] frames = MemoryFrame.createFrames(config.memoryFrameCount);
        ReplacementAlgorithm algorithm = createAlgorithm(config.algorithm);

        // 3. 逐条执行指令
        List<SimulationStep> steps = new ArrayList<>();
        int pageFaultCount = 0;
        int accessTimer = 0;  // 全局访问计时器，用于 LRU 展示最近使用顺序

        for (int i = 0; i < instructions.size(); i++) {
            InstructionRecord inst = instructions.get(i);
            int pageNum = AddressTranslator.getPageNumber(inst.instructionNumber, config.instructionsPerPage);
            int offset = AddressTranslator.getPageOffset(inst.instructionNumber, config.instructionsPerPage);

            SimulationStep step = new SimulationStep();
            step.step = i + 1;
            step.instruction = inst;
            step.pageNumber = pageNum;
            step.pageOffset = offset;
            step.pageFaultCount = pageFaultCount;

            if (pageTable.isValid(pageNum)) {
                // ─── 命中 ───
                int frame = pageTable.getFrame(pageNum);
                step.memoryFrameNumber = frame;
                step.physicalAddress = AddressTranslator.getPhysicalAddress(frame, offset, config.instructionsPerPage);
                step.isPageFault = false;
                step.replacement = null;
                // 记录访问：LRU 算法更新时间戳、全局计时器、访问次数
                algorithm.onPageAccess(pageNum);
                pageTable.setAccessTime(pageNum, ++accessTimer);
                pageTable.incrementAccessCount(pageNum);
            } else {
                // ─── 缺页 ───
                pageFaultCount++;
                step.isPageFault = true;
                step.pageFaultCount = pageFaultCount;

                int emptyFrame = findEmptyFrame(frames);
                if (emptyFrame != -1) {
                    // 有空闲内存块，直接装入
                    frames[emptyFrame].loadPage(pageNum);
                    pageTable.setValid(pageNum, true, emptyFrame);
                    pageTable.recordLoadTime(pageNum);
                    pageTable.setAccessTime(pageNum, ++accessTimer);
                    algorithm.onPageLoad(pageNum);
                    step.memoryFrameNumber = emptyFrame;
                    step.physicalAddress = AddressTranslator.getPhysicalAddress(emptyFrame, offset, config.instructionsPerPage);
                    step.replacement = null;
                } else {
                    // 无空闲块，执行页面置换
                    int victimPage = algorithm.selectVictim(pageTable);
                    int victimFrame = pageTable.getFrame(victimPage);

                    // 换出牺牲页，换入新页
                    pageTable.setValid(victimPage, false, -1);
                    pageTable.setValid(pageNum, true, victimFrame);
                    frames[victimFrame].loadPage(pageNum);
                    pageTable.recordLoadTime(pageNum);
                    pageTable.setAccessTime(pageNum, ++accessTimer);
                    algorithm.onPageLoad(pageNum);

                    step.memoryFrameNumber = victimFrame;
                    step.physicalAddress = AddressTranslator.getPhysicalAddress(victimFrame, offset, config.instructionsPerPage);
                    step.replacement = "页" + victimPage + "→页" + pageNum;
                }
                // 缺页装入也算一次访问
                pageTable.incrementAccessCount(pageNum);
            }

            // 记录当前内存块快照（含最近访问时间戳）
            step.memoryFrames = MemoryFrameSnapshot.snapshot(frames, pageTable);
            steps.add(step);
        }

        // 4. 组装结果
        SimulationResult result = new SimulationResult();
        result.algorithm = algorithm.getName().toLowerCase();
        result.seed = seed;
        result.config = config;
        result.instructions = instructions;
        result.steps = steps;
        result.totalPageFaults = pageFaultCount;
        result.pageFaultRate = (double) pageFaultCount / config.totalInstructions;
        result.hitRate = 1.0 - result.pageFaultRate;

        return result;
    }

    /** 查找第一个空闲内存块 */
    private static int findEmptyFrame(MemoryFrame[] frames) {
        for (int i = 0; i < frames.length; i++) {
            if (!frames[i].occupied) return i;
        }
        return -1;
    }

    /** 根据算法名创建置换算法实例 */
    static ReplacementAlgorithm createAlgorithm(String name) {
        switch (name.toLowerCase()) {
            case "fifo": return new FifoAlgorithm();
            case "lru":  return new LruAlgorithm();
            default:
                throw new IllegalArgumentException("不支持的算法: " + name + "（支持 fifo / lru）");
        }
    }
}
