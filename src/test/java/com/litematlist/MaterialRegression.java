package com.litematlist;

import com.litematlist.api.PlayerControlRegression;
import com.litematlist.api.UploadInventoryRegression;
import com.litematlist.client.RefreshRegression;
import com.litematlist.gui.PersistenceRegression;
import com.litematlist.hud.HudPageRegression;
import com.litematlist.material.MaterialIoRegression;
import com.litematlist.material.upload.UploadRegression;
import com.litematlist.preview.PreviewRegression;
import com.litematlist.recipe.RecipePathRegression;
import com.litematlist.stocking.StockingSelectionRegression;

public final class MaterialRegression {
    private MaterialRegression() {}

    public static void main(String[] args) throws Exception {
        MaterialIoRegression.run();
        UploadRegression.run();
        UploadInventoryRegression.run();
        RecipePathRegression.run();
        RefreshRegression.run();
        HudPageRegression.run();
        PreviewRegression.run();
        StockingSelectionRegression.run();
        PersistenceRegression.run();
        PlayerControlRegression.run();
        System.out.println("LitematList regression suites passed");
    }
}
