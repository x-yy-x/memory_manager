/**
 * 内存块，表示一个可装入页面的物理内存框。
 */
public class MemoryFrame {
    public int frameNumber; // 内存块号
    public int pageNumber;  // 当前装入的页号，-1 表示空闲
    public boolean occupied; // 是否被占用

    public MemoryFrame(int frameNumber) {
        this.frameNumber = frameNumber;
        this.pageNumber = -1;
        this.occupied = false;
    }

    /** 创建指定数量的初始空闲内存块 */
    public static MemoryFrame[] createFrames(int count) {
        MemoryFrame[] frames = new MemoryFrame[count];
        for (int i = 0; i < count; i++) {
            frames[i] = new MemoryFrame(i);
        }
        return frames;
    }

    /** 将页面装入此内存块 */
    public void loadPage(int pageNumber) {
        this.pageNumber = pageNumber;
        this.occupied = true;
    }

    /** 清空此内存块 */
    public void clear() {
        this.pageNumber = -1;
        this.occupied = false;
    }
}
