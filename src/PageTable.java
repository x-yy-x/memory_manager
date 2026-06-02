/**
 * 页表，管理所有页面的有效位、所在内存块号、访问时间和访问次数。
 */
public class PageTable {

    private PageTableEntry[] entries;
    private int loadTimer = 0;  // 全局加载计数器，用于记录页面加载顺序

    public PageTable(int totalPages) {
        entries = new PageTableEntry[totalPages];
        for (int i = 0; i < totalPages; i++) {
            entries[i] = new PageTableEntry();
            entries[i].pageNumber = i;
            entries[i].frameNumber = -1;
            entries[i].valid = false;
            entries[i].accessTime = 0;
            entries[i].accessCount = 0;
            entries[i].loadTime = 0;
        }
    }

    /** 判断页面是否在内存中 */
    public boolean isValid(int pageNumber) {
        return entries[pageNumber].valid;
    }

    /** 获取页面所在的内存块号 */
    public int getFrame(int pageNumber) {
        return entries[pageNumber].frameNumber;
    }

    /** 设置页面的有效位和所在块号 */
    public void setValid(int pageNumber, boolean valid, int frameNumber) {
        entries[pageNumber].valid = valid;
        entries[pageNumber].frameNumber = frameNumber;
    }

    /** 设置页面的访问时间（用于 LRU） */
    public void setAccessTime(int pageNumber, int time) {
        entries[pageNumber].accessTime = time;
    }

    /** 获取页面的访问时间（用于 LRU） */
    public int getAccessTime(int pageNumber) {
        return entries[pageNumber].accessTime;
    }

    /** 增加页面访问次数（用于 LRU 展示） */
    public void incrementAccessCount(int pageNumber) {
        entries[pageNumber].accessCount++;
    }

    /** 获取页面累计访问次数 */
    public int getAccessCount(int pageNumber) {
        return entries[pageNumber].accessCount;
    }

    /** 记录页面加载时间并返回当前计时器值 */
    public int recordLoadTime(int pageNumber) {
        entries[pageNumber].loadTime = ++loadTimer;
        return entries[pageNumber].loadTime;
    }

    /** 获取页面加载时间戳（越小越早加载，用于 FIFO 队列排序） */
    public int getLoadTime(int pageNumber) {
        return entries[pageNumber].loadTime;
    }

    static class PageTableEntry {
        int pageNumber;
        int frameNumber;
        boolean valid;
        int accessTime;     // 最近访问时间（LRU 置换用）
        int accessCount;    // 累计访问次数（LRU 展示用）
        int loadTime;       // 加载时间戳（FIFO 队列顺序用）
    }
}
