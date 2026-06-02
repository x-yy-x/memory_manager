import java.util.HashMap;
import java.util.Map;

/**
 * LRU（最近最久未使用）页面置换算法。
 * 置换最长时间未被访问的页面。
 * 实现方式：时间戳法，每次访问时递增计时器。
 */
public class LruAlgorithm implements ReplacementAlgorithm {

    /** 每个页面的最近访问时间 */
    private Map<Integer, Integer> accessTimes = new HashMap<>();
    private int timer = 0;

    @Override
    public void onPageAccess(int pageNumber) {
        accessTimes.put(pageNumber, ++timer);
    }

    @Override
    public void onPageLoad(int pageNumber) {
        accessTimes.put(pageNumber, ++timer);
    }

    @Override
    public int selectVictim(PageTable pageTable) {
        int minTime = Integer.MAX_VALUE;
        int victim = -1;

        for (Map.Entry<Integer, Integer> entry : accessTimes.entrySet()) {
            int page = entry.getKey();
            // 只考虑当前仍在内存中的页面
            if (pageTable.isValid(page)) {
                int time = entry.getValue();
                if (time < minTime) {
                    minTime = time;
                    victim = page;
                }
            }
        }

        // 从跟踪中移除被置换的页面
        if (victim != -1) {
            accessTimes.remove(victim);
        }

        return victim;
    }

    @Override
    public String getName() {
        return "LRU";
    }
}
