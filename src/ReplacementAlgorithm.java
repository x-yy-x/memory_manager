/**
 * 页面置换算法接口。
 * 所有置换算法必须实现此接口，保证可替换性。
 */
public interface ReplacementAlgorithm {

    /** 页面被命中访问时调用 */
    void onPageAccess(int pageNumber);

    /** 页面被装入内存时调用 */
    void onPageLoad(int pageNumber);

    /**
     * 选择一个页面作为被置换的牺牲页。
     * @param pageTable 当前页表（用于 LRU 查询访问时间）
     * @return 被置换的页号
     */
    int selectVictim(PageTable pageTable);

    /** 获取算法名称 */
    String getName();
}
