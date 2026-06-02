import java.util.List;

/**
 * 完整模拟结果，包含配置、指令序列、每步结果和统计。
 */
public class SimulationResult {
    public String algorithm;                 // 算法名
    public int seed;                         // 使用的随机种子
    public Config config;                    // 模拟配置
    public List<InstructionRecord> instructions; // 指令访问序列
    public List<SimulationStep> steps;       // 每步模拟结果
    public int totalPageFaults;              // 总缺页次数
    public double pageFaultRate;             // 缺页率 (0~1)
    public double hitRate;                   // 命中率 (0~1)
}
