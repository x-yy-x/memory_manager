/**
 * 模拟过程中单步执行的结果。
 */
public class SimulationStep {
    public int step;                   // 当前步数 (1~320)
    public InstructionRecord instruction; // 当前指令
    public int pageNumber;             // 页号
    public int pageOffset;             // 页内偏移
    public Integer memoryFrameNumber;  // 所在内存块号，null 表示缺页未命中
    public Integer physicalAddress;    // 物理地址，null 表示缺页
    public boolean isPageFault;        // 是否发生缺页
    public String replacement;         // "victimPage → newPage"，无则为 null
    public int pageFaultCount;         // 累计缺页次数
    public MemoryFrameSnapshot[] memoryFrames; // 当前内存块快照
}
