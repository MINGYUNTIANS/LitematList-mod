package com.litematlist.material.upload;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class UploadRegression {
    private record Source(String name, Path filePath, boolean isProject, boolean uploaded)
            implements UploadSelection.Source {}

    public static void run() {
        selectsOnlyPlayerControlUpload();
        resolvesLegacySelections();
        mergesEditedSourcesOnce();
    }

    private static void selectsOnlyPlayerControlUpload() {
        Source hud = new Source("HUD", Path.of("hud.json"), false, true);
        Source pcp = new Source("PCP", Path.of("pcp.csv"), false, false);
        var entries = List.of(hud, pcp);
        check(UploadSelection.find(null, entries) == null, "HUD upload leaked into PCP");
        check(UploadSelection.find("lost.txt", entries) == null, "Missing PCP entry fell back to HUD");
        check(UploadSelection.find("pcp.csv", List.of(pcp)) == pcp, "Standalone PCP selection missing");
        check(UploadSelection.find("pcp.csv", entries) == pcp, "Different simultaneous uploads mixed");
        check(UploadSelection.find("hud.json", entries) == hud, "Shared explicit selection missing");
        check(UploadSelection.find(null, List.of(pcp)) == null, "Withdrawn PCP entry remained active");
    }

    private static void resolvesLegacySelections() {
        Source project = new Source("Build", null, true, false);
        Source manual = new Source("Spare", null, false, false);
        var entries = List.of(project, manual);
        check(UploadSelection.find("Build", entries) == project, "Old project key lost");
        check(UploadSelection.find("Spare", entries) == manual, "Old manual key lost");
        check(UploadSelection.find("manual:Spare", entries) == manual, "Manual upload missing");
        check(UploadSelection.find("project:Build", entries) == project, "Project upload missing");
        check(UploadSelection.find("project:Spare", entries) == null, "Wrong list type accepted");
    }

    private static void mergesEditedSourcesOnce() {
        UploadTotals<String> totals = new UploadTotals<>((first, next) -> first);
        totals.add("block", "block", 10);
        totals.add("block", "block", 7);
        totals.add("exact", "exact", 3);
        totals.add("bulk", "bulk", Integer.MAX_VALUE);
        totals.add("bulk", "bulk", 1);
        Map<String, Integer> result = new LinkedHashMap<>();
        totals.forEach(Map.of(), result::put);
        check(result.equals(Map.of("block", 17, "exact", 3, "bulk", Integer.MAX_VALUE)), "Incorrect totals");
        result.clear();
        totals.forEach(Map.of("block", 2, "exact", 0, "ignored", 12), result::put);
        check(result.equals(Map.of("block", 2, "bulk", Integer.MAX_VALUE)), "Project edits not applied last");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
