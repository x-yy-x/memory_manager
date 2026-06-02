import java.util.LinkedList;
import java.util.Queue;

/**
 * FIFO（先进先出）页面置换算法。
 * 置换最先进入内存的页面，不关注访问频率。
 */
public class FifoAlgorithm implements ReplacementAlgorithm {

    private Queue<Integer> queue = new LinkedList<>();

    @Override
    public void onPageAccess(int pageNumber) {
        // FIFO 不因访问改变顺序
    }

    @Override
    public void onPageLoad(int pageNumber) {
        queue.add(pageNumber);
    }

    @Override
    public int selectVictim(PageTable pageTable) {
        return queue.poll();
    }

    @Override
    public String getName() {
        return "FIFO";
    }
}
