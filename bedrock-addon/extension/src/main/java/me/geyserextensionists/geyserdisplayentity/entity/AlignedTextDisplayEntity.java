package me.geyserextensionists.geyserdisplayentity.entity;

import net.kyori.adventure.text.Component;
import org.geysermc.geyser.entity.spawn.EntitySpawnContext;
import org.geysermc.geyser.entity.type.TextDisplayEntity;
import org.geysermc.geyser.translator.text.MessageTranslator;
import org.geysermc.mcprotocollib.protocol.data.game.entity.metadata.EntityMetadata;
import org.geysermc.mcprotocollib.protocol.data.game.entity.metadata.type.ByteEntityMetadata;
import org.geysermc.mcprotocollib.protocol.data.game.entity.metadata.type.IntEntityMetadata;

import me.geyserextensionists.geyserdisplayentity.util.TextAlign;

import java.lang.reflect.Field;

/**
 * Geyser draws text displays as Bedrock primitive text, which always centers each line and ignores
 * the Java LEFT/RIGHT alignment bits. Padding every line with spaces up to the widest one makes the
 * centered result look left or right aligned.
 */
public class AlignedTextDisplayEntity extends TextDisplayEntity {

    // Geyser keeps the wrapped text private and has no setter; reflection is the only way in without a Geyser fork
    private static final Field TEXT;

    static {
        try {
            TEXT = TextDisplayEntity.class.getDeclaredField("text");
            TEXT.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private int alignment = TextAlign.CENTER;

    public AlignedTextDisplayEntity(EntitySpawnContext context) {
        super(context);
    }

    @Override
    public void setTextMetadata(EntityMetadata<Component, ?> metadata) {
        super.setTextMetadata(metadata);
        realign();
    }

    @Override
    public void setLineWidth(IntEntityMetadata metadata) {
        super.setLineWidth(metadata);
        realign();
    }

    @Override
    public void setStyleFlags(ByteEntityMetadata metadata) {
        byte flags = metadata.getPrimitiveValue();
        // Java bit mask: 0x08 = align left, 0x10 = align right, neither = center
        alignment = (flags & 0x08) != 0 ? TextAlign.LEFT : (flags & 0x10) != 0 ? TextAlign.RIGHT : TextAlign.CENTER;
        super.setStyleFlags(metadata);
        realign();
    }

    /**
     * Geyser makes only CENTER face the camera and draws every other billboard as FIXED at the entity yaw,
     * so a VERTICAL hologram (the usual one, e.g. FancyHolograms over crates) shows turned to one side on
     * Bedrock. Bedrock primitive text can only face the camera fully or not at all, so CENTER is the closest.
     */
    // ponytail: HORIZONTAL stays fixed (rare); handle it if a server uses it
    @Override
    public Billboard getBillboard() {
        Billboard billboard = super.getBillboard();
        return billboard == Billboard.VERTICAL ? Billboard.CENTER : billboard;
    }

    private void realign() {
        // Metadata setters only mark the display dirty, so this runs before Geyser sends the text
        String wrapped = MessageTranslator.wrapLines(getUnprocessedText(), getLineWidth());
        try {
            TEXT.set(this, TextAlign.align(wrapped, alignment));
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
