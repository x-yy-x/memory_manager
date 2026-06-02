import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 指令访问序列生成器。
 * 按 50% 顺序 + 25% 前地址 + 25% 后地址 的比例生成 320 条指令。
 */
public class InstructionGenerator {

    /**
     * 生成指令访问序列。
     * @param random 已初始化种子 的 Random 实例
     * @param totalInstructions 总指令数
     * @return 指令记录列表
     */
    public static List<InstructionRecord> generate(Random random, int totalInstructions) {
        List<InstructionRecord> instructions = new ArrayList<>();

        // 1. 在 [0, total-2] 中随机选起始指令 m（确保 m+1 有效）
        int m = random.nextInt(totalInstructions - 1);
        tryAdd(instructions, m, "start");

        // 2. 顺序执行 m+1
        tryAdd(instructions, m + 1, "sequential");

        // 重复：前跳 → 顺序 → 后跳 → 顺序
        while (instructions.size() < totalInstructions) {
            // ---- 前跳 ----
            int last = instructions.get(instructions.size() - 1).instructionNumber;
            if (last > 0) {
                int m1 = random.nextInt(last);           // [0, last-1]
                tryAdd(instructions, m1, "frontJump");
                tryAdd(instructions, m1 + 1, "sequential");
            }

            if (instructions.size() >= totalInstructions) break;

            // ---- 后跳 ----
            last = instructions.get(instructions.size() - 1).instructionNumber;
            if (last + 2 < totalInstructions) {          // 至少留 2 条的位置
                int low = last + 1;
                int range = totalInstructions - 2 - low; // 确保 m2+1 ≤ 319
                int m2 = low + random.nextInt(range + 1);
                tryAdd(instructions, m2, "backJump");
                tryAdd(instructions, m2 + 1, "sequential");
            }
        }

        // 截断到总指令数
        while (instructions.size() > totalInstructions) {
            instructions.remove(instructions.size() - 1);
        }

        // 修正步号
        for (int i = 0; i < instructions.size(); i++) {
            instructions.get(i).step = i + 1;
        }

        return instructions;
    }

    private static void tryAdd(List<InstructionRecord> list, int instNum, String source) {
        if (instNum >= 0 && instNum < 320) {
            list.add(new InstructionRecord(0, instNum, source));
        }
    }
}
