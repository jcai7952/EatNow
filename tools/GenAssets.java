import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * EatNow 静态资源生成器（零依赖，Java 21 单文件运行）：
 *   在仓库根目录执行  java tools/GenAssets.java
 *
 * 生成内容：
 *   1. eatnow-uniapp/src/static/tabbar/{home,menu,order,mine}[-active].png  —— 小程序 tabBar 图标 81×81
 *   2. eatnow-server/src/main/resources/static/seed/dish-01..25.png、setmeal-01..03.png、logo.png —— 种子数据占位图 400×300
 */
public class GenAssets {

    static final Color BRAND = new Color(0xFF, 0x6B, 0x35);
    static final Color GRAY = new Color(0x99, 0x99, 0x99);

    /** 与 V2__seed.sql 中菜品顺序一致 */
    static final List<String> DISHES = Arrays.asList(
            "招牌红烧肉", "剁椒鱼头", "宫保鸡丁", "糖醋里脊",          // 招牌热菜
            "鱼香肉丝", "麻婆豆腐", "青椒土豆丝", "番茄炒蛋",          // 家常小炒
            "扬州炒饭", "牛肉拉面", "葱油拌面", "米饭",                // 主食米面
            "番茄蛋花汤", "酸辣汤", "玉米排骨汤",                      // 汤羹
            "拍黄瓜", "凉拌木耳", "椒盐花生", "蒜香鸡翅",              // 凉菜小食
            "鲜榨橙汁", "柠檬红茶", "冰镇可乐", "酸梅汤",              // 饮品
            "杨枝甘露", "红豆双皮奶"                                   // 甜品
    );
    static final List<String> SETMEALS = Arrays.asList("单人超值套餐", "双人欢乐套餐", "家庭聚餐套餐");

    /** 每个分类一组渐变色（按 DISHES 顺序映射） */
    static final Color[][] PALETTES = {
            {new Color(0xE8, 0x5D, 0x3D), new Color(0xF7, 0xA0, 0x6A)}, // 招牌热菜 - 红橙
            {new Color(0x3F, 0x9E, 0x6B), new Color(0x8C, 0xD1, 0x9A)}, // 家常小炒 - 绿
            {new Color(0xE0, 0xA1, 0x2E), new Color(0xF5, 0xD3, 0x7A)}, // 主食 - 金黄
            {new Color(0xD9, 0x6A, 0x3B), new Color(0xF0, 0xB2, 0x84)}, // 汤羹 - 暖棕
            {new Color(0x4C, 0x9F, 0xB2), new Color(0x9E, 0xD9, 0xE0)}, // 凉菜 - 青
            {new Color(0x5B, 0x7F, 0xE0), new Color(0xA5, 0xBB, 0xF5)}, // 饮品 - 蓝
            {new Color(0xC7, 0x5B, 0xA8), new Color(0xEE, 0xA8, 0xD8)}, // 甜品 - 粉紫
            {new Color(0xFF, 0x6B, 0x35), new Color(0xFF, 0xB0, 0x7A)}, // 套餐 - 品牌色
    };
    static final int[] CATEGORY_SIZES = {4, 4, 4, 3, 4, 4, 2};

    public static void main(String[] args) throws IOException {
        System.setProperty("java.awt.headless", "true");
        File root = new File(args.length > 0 ? args[0] : ".");
        genTabbar(new File(root, "eatnow-uniapp/src/static/tabbar"));
        genSeedImages(new File(root, "eatnow-server/src/main/resources/static/seed"));
        System.out.println("done.");
    }

    // ------------------------------------------------------------------ tabBar

    static void genTabbar(File dir) throws IOException {
        dir.mkdirs();
        String[] names = {"home", "menu", "order", "mine"};
        for (String name : names) {
            ImageIO.write(icon(name, GRAY), "png", new File(dir, name + ".png"));
            ImageIO.write(icon(name, BRAND), "png", new File(dir, name + "-active.png"));
            System.out.println("tabbar: " + name);
        }
    }

    /** 以 4 倍尺寸绘制后缩放到 81×81，边缘更平滑 */
    static BufferedImage icon(String name, Color color) {
        int big = 324, size = 81;
        BufferedImage img = new BufferedImage(big, big, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        setupHints(g);
        g.setColor(color);
        g.setStroke(new BasicStroke(26f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (name) {
            case "home" -> drawHome(g, big);
            case "menu" -> drawBowl(g, big);
            case "order" -> drawReceipt(g, big);
            case "mine" -> drawPerson(g, big);
            default -> throw new IllegalArgumentException(name);
        }
        g.dispose();
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = out.createGraphics();
        setupHints(g2);
        g2.drawImage(img.getScaledInstance(size, size, Image.SCALE_SMOOTH), 0, 0, null);
        g2.dispose();
        return out;
    }

    static void drawHome(Graphics2D g, int s) {
        // 屋顶
        Path2D roof = new Path2D.Double();
        roof.moveTo(s * 0.12, s * 0.50);
        roof.lineTo(s * 0.50, s * 0.15);
        roof.lineTo(s * 0.88, s * 0.50);
        g.draw(roof);
        // 房体
        g.draw(new RoundRectangle2D.Double(s * 0.24, s * 0.46, s * 0.52, s * 0.40, 20, 20));
        // 门
        g.fill(new RoundRectangle2D.Double(s * 0.43, s * 0.60, s * 0.14, s * 0.26, 12, 12));
    }

    static void drawBowl(Graphics2D g, int s) {
        // 碗身：下半椭圆
        g.fill(new Arc2D.Double(s * 0.12, s * 0.30, s * 0.76, s * 0.62, 180, 180, Arc2D.CHORD));
        // 碗口
        g.draw(new Line2D.Double(s * 0.10, s * 0.46, s * 0.90, s * 0.46));
        // 筷子
        g.setStroke(new BasicStroke(18f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(s * 0.30, s * 0.10, s * 0.62, s * 0.42));
        g.draw(new Line2D.Double(s * 0.44, s * 0.08, s * 0.72, s * 0.40));
    }

    static void drawReceipt(Graphics2D g, int s) {
        g.draw(new RoundRectangle2D.Double(s * 0.20, s * 0.12, s * 0.60, s * 0.76, 24, 24));
        g.setStroke(new BasicStroke(20f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            double y = s * (0.34 + i * 0.16);
            g.draw(new Line2D.Double(s * 0.34, y, s * 0.66, y));
        }
    }

    static void drawPerson(Graphics2D g, int s) {
        g.fill(new Ellipse2D.Double(s * 0.33, s * 0.10, s * 0.34, s * 0.34));
        g.fill(new Arc2D.Double(s * 0.14, s * 0.50, s * 0.72, s * 0.72, 0, 180, Arc2D.CHORD));
    }

    // ------------------------------------------------------------------ seed images

    static void genSeedImages(File dir) throws IOException {
        dir.mkdirs();
        Font font = pickFont();
        int idx = 0;
        for (int c = 0; c < CATEGORY_SIZES.length; c++) {
            for (int k = 0; k < CATEGORY_SIZES[c]; k++) {
                String name = DISHES.get(idx);
                String file = String.format("dish-%02d.png", idx + 1);
                ImageIO.write(placeholder(name, PALETTES[c], font, 400, 300), "png", new File(dir, file));
                idx++;
            }
        }
        for (int i = 0; i < SETMEALS.size(); i++) {
            String file = String.format("setmeal-%02d.png", i + 1);
            ImageIO.write(placeholder(SETMEALS.get(i), PALETTES[7], font, 400, 300), "png", new File(dir, file));
        }
        ImageIO.write(logo(font), "png", new File(dir, "logo.png"));
        System.out.println("seed images: " + (idx + SETMEALS.size() + 1) + " files -> " + dir.getPath());
    }

    static BufferedImage placeholder(String text, Color[] palette, Font font, int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        setupHints(g);
        g.setPaint(new GradientPaint(0, 0, palette[0], w, h, palette[1]));
        g.fillRect(0, 0, w, h);
        // 装饰圆
        g.setColor(new Color(255, 255, 255, 40));
        g.fill(new Ellipse2D.Double(w * 0.62, -h * 0.25, w * 0.6, w * 0.6));
        g.fill(new Ellipse2D.Double(-w * 0.15, h * 0.55, w * 0.45, w * 0.45));
        // 中央圆盘
        double d = h * 0.62;
        g.setColor(new Color(255, 255, 255, 60));
        g.fill(new Ellipse2D.Double((w - d) / 2, (h - d) / 2, d, d));
        g.setColor(new Color(255, 255, 255, 110));
        double d2 = d * 0.78;
        g.fill(new Ellipse2D.Double((w - d2) / 2, (h - d2) / 2, d2, d2));
        // 文字
        g.setFont(font.deriveFont(Font.BOLD, text.length() > 5 ? 30f : 36f));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(text);
        int tx = (w - tw) / 2, ty = h / 2 + fm.getAscent() / 2 - 4;
        g.setColor(new Color(0, 0, 0, 60));
        g.drawString(text, tx + 2, ty + 2);
        g.setColor(Color.WHITE);
        g.drawString(text, tx, ty);
        g.dispose();
        return img;
    }

    static BufferedImage logo(Font font) {
        int s = 240;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        setupHints(g);
        g.setPaint(new GradientPaint(0, 0, BRAND, s, s, new Color(0xFF, 0x9A, 0x56)));
        g.fill(new RoundRectangle2D.Double(0, 0, s, s, 56, 56));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // 碗 + 筷子
        g.fill(new Arc2D.Double(s * 0.18, s * 0.42, s * 0.64, s * 0.46, 180, 180, Arc2D.CHORD));
        g.draw(new Line2D.Double(s * 0.16, s * 0.54, s * 0.84, s * 0.54));
        g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(s * 0.34, s * 0.20, s * 0.60, s * 0.50));
        g.draw(new Line2D.Double(s * 0.46, s * 0.17, s * 0.68, s * 0.47));
        g.setFont(font.deriveFont(Font.BOLD, 30f));
        FontMetrics fm = g.getFontMetrics();
        String t = "EatNow";
        g.drawString(t, (s - fm.stringWidth(t)) / 2, s - 26);
        g.dispose();
        return img;
    }

    // ------------------------------------------------------------------ utils

    static Font pickFont() {
        String[] candidates = {"Microsoft YaHei", "微软雅黑", "SimHei", "黑体", "PingFang SC", "Noto Sans CJK SC", "WenQuanYi Micro Hei", "SimSun"};
        java.util.Set<String> available = new java.util.HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String c : candidates) {
            if (available.contains(c)) {
                System.out.println("font: " + c);
                return new Font(c, Font.BOLD, 32);
            }
        }
        System.out.println("font: Dialog (fallback)");
        return new Font(Font.DIALOG, Font.BOLD, 32);
    }

    static void setupHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
}
