package com.bioforge;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** 注册玩家生物档案附件数据。 */
public final class ModAttachments {
    private ModAttachments() {
    }

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, BioForgeMod.MODID);

    /** 玩家体质 + 基因槽，随存档持久化并在死亡后保留。 */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerBioData>> PLAYER_BIO =
            ATTACHMENTS.register("player_bio",
                    () -> AttachmentType.builder(PlayerBioData::new)
                            .serialize(PlayerBioData.CODEC)
                            .copyOnDeath()
                            .build());
}
