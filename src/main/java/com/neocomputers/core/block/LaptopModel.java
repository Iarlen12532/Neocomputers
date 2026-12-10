package com.neocomputers.core.block;

/** GERADO por tools/gen_laptops.py - nao edite a mao. Um item por modelo de notebook: memoria, resolucao e posicao da tela. */
public enum LaptopModel {
    GAMING("compact_computer", "Notebook Gamer", 1024, 640, 400, 1.2f, 3f, 14.8f, 11.5f, 4.14f, new double[][] {{0.5D, 0.0D, 1.8D, 15.5D, 1.68D, 13D}, {0.5D, 0.309D, 12.038D, 15.5D, 11.52D, 16.0D}}),
    PRO("laptop_pro", "Notebook Pro", 1024, 480, 300, 1.4f, 2.5f, 14.6f, 11.1f, 4.16f, new double[][] {{1D, 0.0D, 2D, 15D, 1.17D, 13D}, {1D, 0.309D, 12.038D, 15D, 10.962D, 16.0D}}),
    ULTRA("laptop_ultra", "Ultrabook", 1024, 320, 200, 1.3f, 2.5f, 14.7f, 11f, 4.15f, new double[][] {{1D, 0.0D, 2D, 15D, 1.18D, 13D}, {1D, 0.309D, 12.038D, 15D, 10.869D, 16.0D}}),
    BUSINESS("laptop_business", "Notebook Executivo", 512, 320, 200, 1.7f, 2.9f, 14.3f, 11.3f, 4.16f, new double[][] {{1D, 0.0D, 2D, 15D, 1.55D, 13D}, {1D, 0.309D, 12.038D, 15D, 11.335D, 16.0D}}),
    CLOUD("laptop_chrome", "Notebook Nuvem", 512, 240, 150, 1.6f, 2.7f, 14.4f, 11.2f, 4.16f, new double[][] {{1D, 0.0D, 2.2D, 15D, 1.25D, 13D}, {1D, 0.309D, 12.038D, 15D, 11.15D, 16.0D}}),
    RETRO("laptop_retro", "Notebook Retro", 256, 160, 100, 2.4f, 3.6f, 13.6f, 11.2f, 4.71f, new double[][] {{1D, 0.0D, 1.6D, 15D, 2.95D, 13.4D}, {1D, 0.309D, 11.919D, 15D, 12.065D, 16.0D}}),
    BASIC("laptop_basic", "Notebook Basico", 256, 160, 100, 2f, 3f, 14f, 11f, 4.12f, new double[][] {{1D, 0.0D, 2D, 15D, 1.1D, 13D}, {1D, 0.309D, 12.038D, 15D, 11.316D, 16.0D}});

    public static final float PIVOT_Y = 0.5f, PIVOT_Z = 3.5f, LID_ANGLE = -22.5f;

    public final String blockId, title;
    public final int memoryKb, maxW, maxH;
    /** Retangulo da tela na tampa (pixels do modelo, antes de inclinar) e o z da frente da tampa. */
    public final float sx0, sy0, sx1, sy1, sz;
    /** Caixas de colisao no padrao "norte" do ShapeUtil. */
    public final double[][] boxes;

    LaptopModel(String blockId, String title, int memoryKb, int maxW, int maxH, float sx0, float sy0, float sx1, float sy1, float sz, double[][] boxes) {
        this.blockId = blockId; this.title = title; this.memoryKb = memoryKb; this.maxW = maxW; this.maxH = maxH;
        this.sx0 = sx0; this.sy0 = sy0; this.sx1 = sx1; this.sy1 = sy1; this.sz = sz; this.boxes = boxes;
    }
}
