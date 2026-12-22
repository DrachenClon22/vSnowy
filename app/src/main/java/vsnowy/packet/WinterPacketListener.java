
package vsnowy.packet;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.world.biome.Biome;
import com.github.retrooper.packetevents.protocol.world.biome.Biomes;
import com.github.retrooper.packetevents.protocol.world.chunk.BaseChunk;
import com.github.retrooper.packetevents.protocol.world.chunk.Column;
import com.github.retrooper.packetevents.protocol.world.chunk.impl.v_1_18.Chunk_v1_18;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.DataPalette;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChangeGameState;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChunkData;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.proxy.ProxyServer;

public class WinterPacketListener extends PacketListenerAbstract {

    private final ProxyServer server;
    private final PluginContainer pluginContainer;
    private final WeatherPacketHandler weatherPacketHandler;

    public WinterPacketListener(
            ProxyServer server,
            PluginContainer pluginContainer,
            WeatherPacketHandler weatherPacketHandler
    ) {
        super(PacketListenerPriority.NORMAL);
        this.server = server;
        this.pluginContainer = pluginContainer;
        this.weatherPacketHandler = weatherPacketHandler;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {

        UUID playerId = event.getUser().getUUID();

        // Данные чанков
        if (event.getPacketType() == PacketType.Play.Server.CHUNK_DATA) {
            try {
                if (weatherPacketHandler.getSnow(playerId.toString())) {
                    makeChunkWinter(event);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        // 1. При входе в мир (JOIN_GAME) включаем осадки и ставим максимальную
        // интенсивность (1.0f)
        if (event.getPacketType() == PacketType.Play.Server.JOIN_GAME) {
            try {
                if (weatherPacketHandler.getSnow(playerId.toString())) {
                    handlePlayerJoin(event.getUser());
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        // 2. Перехватываем погодные пакеты от бэкенд-сервера
        if (event.getPacketType() == PacketType.Play.Server.CHANGE_GAME_STATE) {
            try {
                if (weatherPacketHandler.getSnow(playerId.toString())) {
                    handlePlayerWeather(event);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void handlePlayerJoin(User user) {
        server.getScheduler().buildTask(pluginContainer, () -> {
            try {
                if (!weatherPacketHandler.getSnow(user.getUUID().toString())) {
                    return;
                }
            } catch (SQLException e) {
                e.printStackTrace();
                return;
            }

            user.sendPacket(new WrapperPlayServerChangeGameState(
                    WrapperPlayServerChangeGameState.Reason.BEGIN_RAINING, 0f));
            user.sendPacket(new WrapperPlayServerChangeGameState(
                    WrapperPlayServerChangeGameState.Reason.RAIN_LEVEL_CHANGE, 0.4f));
        }).delay(1, TimeUnit.SECONDS).schedule();
    }

    private static void handlePlayerWeather(PacketSendEvent event) {
        WrapperPlayServerChangeGameState packet = new WrapperPlayServerChangeGameState(event);

        // Не даём серверу выключить осадки
        if (packet.getReason() == WrapperPlayServerChangeGameState.Reason.END_RAINING) {
            event.setCancelled(true);
        }

        // Если сервер пытается обнулить силу дождя — принудительно ставим 1.0f
        if (packet.getReason() == WrapperPlayServerChangeGameState.Reason.RAIN_LEVEL_CHANGE) {
            packet.setValue(0.4f);
            packet.write();
        }
    }

    private static void makeChunkWinter(PacketSendEvent event) {
        ClientVersion clientVersion = event.getUser().getClientVersion();
        int winterBiomeId = getWinterBiome(clientVersion).getId(clientVersion);
        WrapperPlayServerChunkData packet = new WrapperPlayServerChunkData(event);
        Column column = packet.getColumn();

        if (clientVersion.isNewerThanOrEquals(ClientVersion.V_1_18)) {
            for (BaseChunk baseChunk : column.getChunks()) {
                if (!(baseChunk instanceof Chunk_v1_18 chunk)) {
                    continue;
                }

                DataPalette biomeData = chunk.getBiomeData();
                if (biomeData == null) {
                    continue;
                }

                for (int x = 0; x < 4; x++) {
                    for (int y = 0; y < 4; y++) {
                        for (int z = 0; z < 4; z++) {
                            biomeData.set(x, y, z, winterBiomeId);
                        }
                    }
                }
            }
        } else if (column.hasBiomeData()) {
            int[] biomeDataInts = column.getBiomeDataInts();
            if (biomeDataInts != null) {
                Arrays.fill(biomeDataInts, winterBiomeId);
            }

            byte[] biomeDataBytes = column.getBiomeDataBytes();
            if (biomeDataBytes != null) {
                Arrays.fill(biomeDataBytes, (byte) winterBiomeId);
            }
        }

        packet.write();
    }

    private static Biome getWinterBiome(ClientVersion clientVersion) {
        return clientVersion.isOlderThan(ClientVersion.V_1_18)
                ? Biomes.SNOWY_TUNDRA
                : Biomes.SNOWY_PLAINS;
    }
}