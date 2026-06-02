/**
 * 内存块快照，记录某一时刻各内存块中装入的页号及其元数据。
 * recencyTime 用于 LRU 展示最近使用顺序（越大越最近访问）。
 * loadTime 用于 FIFO 展示页面加载顺序（越小越早加载）。
 */
public class MemoryFrameSnapshot {
    public int frameNumber;
    public int pageNumber;    // -1 表示空闲
    public int recencyTime;   // 最近访问时间戳（LRU 展示用，越大越最近）
    public int loadTime;      // 加载时间戳（FIFO 展示用，越小越早加载）

    public MemoryFrameSnapshot() {}

    public MemoryFrameSnapshot(int frameNumber, int pageNumber, int recencyTime, int loadTime) {
        this.frameNumber = frameNumber;
        this.pageNumber = pageNumber;
        this.recencyTime = recencyTime;
        this.loadTime = loadTime;
    }

    /** 从 MemoryFrame 数组创建快照，并读取页表中的访问时间和加载时间 */
    public static MemoryFrameSnapshot[] snapshot(MemoryFrame[] frames, PageTable pageTable) {
        MemoryFrameSnapshot[] snaps = new MemoryFrameSnapshot[frames.length];
        for (int i = 0; i < frames.length; i++) {
            int pageNum = frames[i].pageNumber;
            int recencyTime = 0;
            int loadTime = 0;
            if (pageNum >= 0 && pageTable != null) {
                recencyTime = pageTable.getAccessTime(pageNum);
                loadTime = pageTable.getLoadTime(pageNum);
            }
            snaps[i] = new MemoryFrameSnapshot(i, pageNum, recencyTime, loadTime);
        }
        return snaps;
    }
}
