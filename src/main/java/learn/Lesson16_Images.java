package learn;

import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.UserMessage;
import learn.shared.Models;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Base64;

/**
 * LESSON 16 — Images as input (multimodal).
 *
 * A UserMessage can carry text AND images. The image is sent either as a public URL or, as here, as
 * base64 data. Combined with structured output (Lesson 2) a picture becomes a Java object.
 *
 * Needs a model that accepts images. A text-only model will reject the request or ignore the picture.
 */
public class Lesson16_Images {

    public record BookCover(String title, String author, double price) {}

    interface CoverReader {
        BookCover read(@UserMessage String instruction, @UserMessage ImageContent image);
    }

    public static void run() {
        CoverReader reader = AiServices.create(CoverReader.class, Models.chat());
        var image = ImageContent.from(drawCover(), "image/png");
        System.out.println(reader.read("Read this book cover.", image));
    }

    /** Draws a simple cover at runtime, so the repository holds no image files. */
    private static String drawCover() {
        var image = new BufferedImage(420, 560, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(20, 40, 90));
        g.fillRect(0, 0, 420, 560);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 52));
        g.drawString("Clean Code", 50, 170);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 28));
        g.drawString("Robert C. Martin", 100, 240);
        g.setColor(Color.YELLOW);
        g.drawString("$38.50", 160, 480);
        g.dispose();
        try (var out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void main(String[] args) { run(); }
}
