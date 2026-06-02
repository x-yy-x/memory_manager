import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/**
 * JSON 序列化工具。
 * 不使用第三方库，纯手工构建 JSON 字符串。
 */
public class JsonSerializer {

    /**
     * 将模拟结果序列化为 JSON 并写入文件。
     */
    public static void toFile(SimulationResult result, String filePath) {
        String json = toJson(result);
        try (FileWriter writer = new FileWriter(filePath)) {
            writer.write(json);
            System.out.printf("[JSON] 结果已导出到 %s%n", filePath);
        } catch (IOException e) {
            System.err.println("[错误] 写入 JSON 文件失败: " + e.getMessage());
        }
    }

    /**
     * 将模拟结果序列化为格式化的 JSON 字符串。
     */
    public static String toJson(SimulationResult result) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        field(sb, 1, "algorithm", result.algorithm);
        field(sb, 1, "seed", result.seed);

        // config
        sb.append("  \"config\": {\n");
        field(sb, 2, "totalInstructions", result.config.totalInstructions);
        field(sb, 2, "instructionsPerPage", result.config.instructionsPerPage);
        field(sb, 2, "totalPages", result.config.getTotalPages());
        fieldLast(sb, 2, "memoryFrameCount", result.config.memoryFrameCount);
        sb.append("  },\n");

        // instructions array
        fieldArray(sb, 1, "instructions", result.instructions, (inst, b) -> {
            b.append("{\n");
            field(b, 2, "step", inst.step);
            field(b, 2, "instructionNumber", inst.instructionNumber);
            fieldLast(b, 2, "source", inst.source);
            b.append("      }");
        });

        sb.append(",\n");

        // steps array
        sb.append("  \"steps\": [\n");
        for (int i = 0; i < result.steps.size(); i++) {
            SimulationStep step = result.steps.get(i);
            sb.append("    {\n");
            field(sb, 2, "step", step.step);

            // instruction
            sb.append("      \"instruction\": {\n");
            field(sb, 3, "step", step.instruction.step);
            field(sb, 3, "instructionNumber", step.instruction.instructionNumber);
            fieldLast(sb, 3, "source", step.instruction.source);
            sb.append("      },\n");

            field(sb, 2, "pageNumber", step.pageNumber);
            field(sb, 2, "pageOffset", step.pageOffset);
            fieldNull(sb, 2, "memoryFrameNumber", step.memoryFrameNumber);
            fieldNull(sb, 2, "physicalAddress", step.physicalAddress);
            field(sb, 2, "isPageFault", step.isPageFault);
            fieldNullStr(sb, 2, "replacement", step.replacement);
            field(sb, 2, "pageFaultCount", step.pageFaultCount);

            // memoryFrames array
            sb.append("      \"memoryFrames\": [\n");
            for (int j = 0; j < step.memoryFrames.length; j++) {
                MemoryFrameSnapshot mf = step.memoryFrames[j];
                sb.append("        {");
                sb.append("\"frameNumber\": ").append(mf.frameNumber);
                sb.append(", \"pageNumber\": ").append(mf.pageNumber);
                sb.append(", \"recencyTime\": ").append(mf.recencyTime);
                sb.append(", \"loadTime\": ").append(mf.loadTime);
                sb.append("}");
                if (j < step.memoryFrames.length - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("      ]\n");

            sb.append("    }");
            if (i < result.steps.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        // summary fields
        field(sb, 1, "totalPageFaults", result.totalPageFaults);
        field(sb, 1, "pageFaultRate", result.pageFaultRate);
        fieldLast(sb, 1, "hitRate", result.hitRate);

        sb.append("}\n");
        return sb.toString();
    }

    // ─── JSON 构建辅助方法 ───

    private static void indent(StringBuilder sb, int level) {
        for (int i = 0; i < level; i++) sb.append("  ");
    }

    private static void field(StringBuilder sb, int indent, String name, String value) {
        indent(sb, indent);
        sb.append('"').append(name).append("\": \"").append(escape(value)).append("\",\n");
    }

    private static void fieldLast(StringBuilder sb, int indent, String name, String value) {
        indent(sb, indent);
        sb.append('"').append(name).append("\": \"").append(escape(value)).append("\"\n");
    }

    private static void field(StringBuilder sb, int indent, String name, int value) {
        indent(sb, indent);
        sb.append('"').append(name).append("\": ").append(value).append(",\n");
    }

    private static void fieldLast(StringBuilder sb, int indent, String name, int value) {
        indent(sb, indent);
        sb.append('"').append(name).append("\": ").append(value).append("\n");
    }

    private static void field(StringBuilder sb, int indent, String name, double value) {
        indent(sb, indent);
        sb.append('"').append(name).append("\": ").append(value).append(",\n");
    }

    private static void fieldLast(StringBuilder sb, int indent, String name, double value) {
        indent(sb, indent);
        sb.append('"').append(name).append("\": ").append(value).append("\n");
    }

    private static void field(StringBuilder sb, int indent, String name, boolean value) {
        indent(sb, indent);
        sb.append('"').append(name).append("\": ").append(value).append(",\n");
    }

    /** 输出可能为 null 的整数字段（输出 null 或数值） */
    private static void fieldNull(StringBuilder sb, int indent, String name, Integer value) {
        indent(sb, indent);
        sb.append('"').append(name).append("\": ");
        if (value == null) {
            sb.append("null,\n");
        } else {
            sb.append(value).append(",\n");
        }
    }

    /** 输出可能为 null 的字符串字段 */
    private static void fieldNullStr(StringBuilder sb, int indent, String name, String value) {
        indent(sb, indent);
        sb.append('"').append(name).append("\": ");
        if (value == null) {
            sb.append("null,\n");
        } else {
            sb.append('"').append(escape(value)).append("\",\n");
        }
    }

    /** 输出数组字段 */
    private static <T> void fieldArray(StringBuilder sb, int indent, String name,
                                        List<T> items, ArrayItemSerializer<T> serializer) {
        indent(sb, indent);
        sb.append('"').append(name).append("\": [\n");
        for (int i = 0; i < items.size(); i++) {
            indent(sb, indent + 1);
            serializer.serialize(items.get(i), sb);
            if (i < items.size() - 1) sb.append(",");
            sb.append("\n");
        }
        indent(sb, indent);
        sb.append("]");
    }

    @FunctionalInterface
    interface ArrayItemSerializer<T> {
        void serialize(T item, StringBuilder sb);
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
