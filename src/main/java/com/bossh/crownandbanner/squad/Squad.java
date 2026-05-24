package com.bossh.crownandbanner.squad;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class Squad {
    public static final Codec<Squad> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(Squad::id),
            Codec.STRING.fieldOf("owner_player").forGetter(Squad::ownerPlayerId),
            UUIDUtil.STRING_CODEC.fieldOf("leader_entity").forGetter(Squad::leaderEntityId),
            UUIDUtil.STRING_CODEC.listOf().fieldOf("members").forGetter(Squad::memberEntityIds),
            Codec.STRING.fieldOf("command").forGetter(s -> s.command.name()),
            Codec.STRING.fieldOf("formation").forGetter(s -> s.formation.name()),
            BlockPos.CODEC.optionalFieldOf("anchor").forGetter(s -> s.anchor == null ? java.util.Optional.empty() : java.util.Optional.of(s.anchor)),
            UUIDUtil.STRING_CODEC.optionalFieldOf("attack_target").forGetter(s -> s.attackTarget == null ? java.util.Optional.empty() : java.util.Optional.of(s.attackTarget))
    ).apply(instance, Squad::fromCodec));

    private final UUID id;
    private final String ownerPlayerId;
    private UUID leaderEntityId;
    private final List<UUID> memberEntityIds;
    private SquadCommand command;
    private SquadFormation formation;
    private BlockPos anchor;
    private UUID attackTarget;
    private int patrolIndex;

    public Squad(UUID id, String ownerPlayerId, UUID leaderEntityId, List<UUID> memberEntityIds) {
        this.id = id;
        this.ownerPlayerId = ownerPlayerId;
        this.leaderEntityId = leaderEntityId;
        this.memberEntityIds = new ArrayList<>(memberEntityIds);
        this.command = SquadCommand.FOLLOW;
        this.formation = SquadFormation.LINE;
    }

    private static Squad fromCodec(
            UUID id,
            String ownerPlayerId,
            UUID leaderEntityId,
            List<UUID> members,
            String command,
            String formation,
            java.util.Optional<BlockPos> anchor,
            java.util.Optional<UUID> attackTarget
    ) {
        Squad squad = new Squad(id, ownerPlayerId, leaderEntityId, members);
        squad.command = SquadCommand.valueOf(command);
        squad.formation = SquadFormation.valueOf(formation);
        squad.anchor = anchor.orElse(null);
        squad.attackTarget = attackTarget.orElse(null);
        return squad;
    }

    public UUID id() {
        return id;
    }

    public String ownerPlayerId() {
        return ownerPlayerId;
    }

    public UUID leaderEntityId() {
        return leaderEntityId;
    }

    public List<UUID> memberEntityIds() {
        return List.copyOf(memberEntityIds);
    }

    public List<UUID> allEntityIds() {
        List<UUID> all = new ArrayList<>();
        all.add(leaderEntityId);
        all.addAll(memberEntityIds);
        return all;
    }

    public SquadCommand command() {
        return command;
    }

    public SquadFormation formation() {
        return formation;
    }

    public BlockPos anchor() {
        return anchor;
    }

    public UUID attackTarget() {
        return attackTarget;
    }

    public int patrolIndex() {
        return patrolIndex;
    }

    public void setCommand(SquadCommand command) {
        this.command = command;
    }

    public void setFormation(SquadFormation formation) {
        this.formation = formation;
    }

    public void setAnchor(BlockPos anchor) {
        this.anchor = anchor == null ? null : anchor.immutable();
    }

    public void setAttackTarget(UUID attackTarget) {
        this.attackTarget = attackTarget;
    }

    public void advancePatrol() {
        patrolIndex = (patrolIndex + 1) % 4;
    }

    public int combatPower(int leaderPower, int memberPowerSum) {
        return leaderPower + memberPowerSum;
    }
}
