/**
 * 地址转换工具。
 */
public class AddressTranslator {

    /**
     * 根据指令号计算页号。
     * @param instructionNumber 指令号
     * @param instructionsPerPage 每页指令数
     * @return 页号
     */
    public static int getPageNumber(int instructionNumber, int instructionsPerPage) {
        return instructionNumber / instructionsPerPage;
    }

    /**
     * 根据指令号计算页内偏移。
     * @param instructionNumber 指令号
     * @param instructionsPerPage 每页指令数
     * @return 页内偏移
     */
    public static int getPageOffset(int instructionNumber, int instructionsPerPage) {
        return instructionNumber % instructionsPerPage;
    }

    /**
     * 计算物理地址。
     * @param frameNumber 内存块号
     * @param offset 页内偏移
     * @param instructionsPerPage 每页指令数
     * @return 物理地址
     */
    public static int getPhysicalAddress(int frameNumber, int offset, int instructionsPerPage) {
        return frameNumber * instructionsPerPage + offset;
    }
}
