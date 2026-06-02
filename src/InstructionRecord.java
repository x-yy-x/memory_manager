/**
 * 单条指令记录。
 */
public class InstructionRecord {
    public int step;              // 执行序号 (1~320)
    public int instructionNumber; // 指令号 (0~319)
    public String source;         // 来源: start / sequential / frontJump / backJump

    public InstructionRecord() {}

    public InstructionRecord(int step, int instructionNumber, String source) {
        this.step = step;
        this.instructionNumber = instructionNumber;
        this.source = source;
    }
}
