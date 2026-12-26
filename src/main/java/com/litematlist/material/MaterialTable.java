package com.litematlist.material;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 预览和正式导入共享同一份列定义，物品注册表校验留给导入阶段。 */
record MaterialTable(String name, List<Row> rows) {
    record Row(String item, int total, int missing) {}

    static String fileStem(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(0, dot) : filename;
    }

    static MaterialTable readTxt(BufferedReader input, String filename) throws IOException {
        List<Row> rows = new ArrayList<>();
        String name = fileStem(filename);
        int columns = 0;
        boolean raw = false;
        String line;
        while ((line = input.readLine()) != null) {
            line = line.strip();
            if (!line.startsWith("|") || !line.endsWith("|") || line.length() < 2) continue;
            String body = line.substring(1, line.length() - 1);
            String[] fields = body.split("\\|", -1);
            if (columns == 0) {
                if (fields.length >= 2
                        && fields[0].trim().equalsIgnoreCase("Item")
                        && (fields[1].trim().equalsIgnoreCase("Total")
                                || fields[1].trim().equalsIgnoreCase("Count"))) {
                    columns = fields.length;
                    raw = fields[1].trim().equalsIgnoreCase("Count");
                } else {
                    int first = body.indexOf('\'');
                    int last = body.lastIndexOf('\'');
                    if (first >= 0 && last > first + 1) name = body.substring(first + 1, last);
                }
                continue;
            }
            // 精确物品的自定义名称可能包含竖线。固定数值列从右侧定位。
            int count = fields.length - columns + 1;
            if (count < 1) continue;
            String item = String.join("|", Arrays.copyOf(fields, count));
            addRow(rows, item, fields[count], !raw && columns > 2 ? fields[count + 1] : "");
        }
        return new MaterialTable(name, rows);
    }

    static MaterialTable readCsv(BufferedReader input, String filename) throws IOException {
        List<Row> rows = new ArrayList<>();
        List<String> header = readRecord(input);
        if (header != null) {
            int count = column(header, "Count", column(header, "Total", 1));
            int missing =
                    column(
                            header,
                            "Missing",
                            count == 1 && column(header, "Count", -1) < 0 ? 2 : -1);
            List<String> fields;
            while ((fields = readRecord(input)) != null) {
                if (fields.size() <= count) continue;
                addRow(
                        rows,
                        fields.get(0),
                        fields.get(count),
                        missing >= 0 && missing < fields.size() ? fields.get(missing) : "");
            }
        }
        return new MaterialTable(fileStem(filename), rows);
    }

    private static int column(List<String> fields, String key, int fallback) {
        for (int i = 0; i < fields.size(); i++) {
            if (key.equalsIgnoreCase(fields.get(i).trim())) return i;
        }
        return fallback;
    }

    static void addRow(List<Row> rows, String item, String count, String missing) {
        try {
            int total = Integer.parseInt(count.trim());
            int absent = missing.isBlank() ? 0 : Integer.parseInt(missing.trim());
            if (!item.isBlank() && total > 0 && absent >= 0) {
                rows.add(new Row(item.trim(), total, absent));
            }
        } catch (NumberFormatException ignored) {
            // 跳过损坏行，保留后续有效材料。
        }
    }

    /** CSV 的换行和逗号仅在引号之外分隔记录和字段。 */
    private static List<String> readRecord(BufferedReader input) throws IOException {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        int c;
        while ((c = input.read()) != -1) {
            if (c == '"' && quoted) {
                input.mark(1);
                if (input.read() == '"') field.append('"');
                else {
                    input.reset();
                    quoted = false;
                }
            } else if (c == '"' && field.length() == 0) {
                quoted = true;
            } else if (c == ',' && !quoted) {
                fields.add(field.toString());
                field.setLength(0);
            } else if ((c == '\r' || c == '\n') && !quoted) {
                if (fields.isEmpty() && field.toString().isBlank()) {
                    field.setLength(0);
                    continue;
                }
                break;
            } else if (c != '\uFEFF' || quoted || !fields.isEmpty() || field.length() > 0) {
                field.append((char) c);
            }
        }
        if (quoted) throw new IOException("CSV 字段引号未闭合");
        if (fields.isEmpty() && field.length() == 0) return null;
        fields.add(field.toString());
        return fields;
    }
}
