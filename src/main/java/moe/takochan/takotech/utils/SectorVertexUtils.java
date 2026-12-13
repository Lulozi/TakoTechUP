package moe.takochan.takotech.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * 轮盘扇区顶点计算。
 *
 * <p>
 * 坐标以屏幕中心为原点、Y 轴向下（与 GUI 坐标系一致），角度以度为单位的顺时针方向递增。
 */
public class SectorVertexUtils {

    public final static float RADIUS_IN = 48F; // 默认内圈半径
    public final static float RADIUS_OUT = 115F; // 默认外圈半径
    private final static float PRECISION = 1; // 每度细分一次，减少圆弧边缘的折线感。
    // 原 TakoTech 的排布：首个扇区中心位于正下方（90°）。
    private final static double TOKO_START_ANGLE = 90D;

    /**
     * 计算顶点矩阵表
     *
     * @param n 扇区数量
     * @return 扇区顶点矩阵
     */
    public static List<List<float[][]>> generateSectorVertex(int n) {
        return generateSectorVertex(n, RADIUS_IN, RADIUS_OUT);
    }

    public static List<List<float[][]>> generateSectorVertex(int n, float radiusIn, float radiusOut) {
        return generateSectorVertex(n, radiusIn, radiusOut, TOKO_START_ANGLE);
    }

    /**
     * 计算顶点矩阵表
     *
     * @param n                 扇区数量
     * @param radiusIn          内圈半径
     * @param radiusOut         外圈半径
     * @param firstSectorCenter 首个扇区中心所在角度（度），扇区自此角度按顺时针均分
     * @return 扇区顶点矩阵
     */
    public static List<List<float[][]>> generateSectorVertex(int n, float radiusIn, float radiusOut,
        double firstSectorCenter) {

        List<List<float[][]>> sectors = new ArrayList<>(n);
        if (n <= 0) return sectors;

        double anglePerSector = 360D / n;
        for (int i = 0; i < n; i++) {
            List<float[][]> segments = new ArrayList<>();
            // 扇区以中心角为基准向两侧各展开半个扇区
            float sectorStart = (float) (firstSectorCenter - anglePerSector / 2D + i * anglePerSector);
            float sectorEnd = sectorStart + (float) anglePerSector;
            float angleRange = sectorEnd - sectorStart;

            // 计算分割段数
            int sections = Math.max(1, (int) Math.ceil(angleRange / PRECISION));
            float anglePerSection = angleRange / sections;

            // 计算每个小段的顶点
            for (int s = 0; s < sections; s++) {
                float startAngle = sectorStart + s * anglePerSection;
                float endAngle = startAngle + anglePerSection;

                // 转换为弧度
                float startRad = (float) Math.toRadians(startAngle);
                float endRad = (float) Math.toRadians(endAngle);

                // 计算四个顶点的相对坐标
                float[] pos1Out = { radiusOut * (float) Math.cos(startRad), radiusOut * (float) Math.sin(startRad) };
                float[] pos1In = { radiusIn * (float) Math.cos(startRad), radiusIn * (float) Math.sin(startRad) };
                float[] pos2In = { radiusIn * (float) Math.cos(endRad), radiusIn * (float) Math.sin(endRad) };
                float[] pos2Out = { radiusOut * (float) Math.cos(endRad), radiusOut * (float) Math.sin(endRad) };

                segments.add(new float[][] { pos1Out, pos1In, pos2In, pos2Out });
            }
            sectors.add(segments);
        }
        return sectors;
    }

}
