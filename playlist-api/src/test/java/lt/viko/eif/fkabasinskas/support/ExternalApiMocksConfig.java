package lt.viko.eif.fkabasinskas.support;

import lt.viko.eif.fkabasinskas.service.SpotifyApiService;
import lt.viko.eif.fkabasinskas.service.YoutubeApiPipeline;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@TestConfiguration
public class ExternalApiMocksConfig {

    @Bean
    @Primary
    public SpotifyApiService spotifyApiServiceMock() {
        return Mockito.mock(SpotifyApiService.class);
    }

    @Bean
    @Primary
    public YoutubeApiPipeline youtubeApiPipelineMock() {
        return Mockito.mock(YoutubeApiPipeline.class);
    }

    public static void resetToDefaults(SpotifyApiService spotify, YoutubeApiPipeline youtube) {
        Mockito.reset(spotify, youtube);
        when(spotify.fetchPlaylistData(SpotifyFixtures.VALID_SPOTIFY_ID))
                .thenAnswer(inv -> SpotifyFixtures.playlistFromJson());
        when(youtube.getYoutubeLinkForTrack(anyString()))
                .thenReturn("https://www.youtube.com/watch?v=test-video");
    }
}
