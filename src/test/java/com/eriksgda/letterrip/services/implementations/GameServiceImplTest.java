package com.eriksgda.letterrip.services.implementations;

import com.eriksgda.letterrip.model.game.DailyBonusType;
import com.eriksgda.letterrip.model.game.Game;
import com.eriksgda.letterrip.model.game.GameMode;
import com.eriksgda.letterrip.model.game.GameSession;
import com.eriksgda.letterrip.model.game.dto.DailyBonusAwardDTO;
import com.eriksgda.letterrip.model.game.dto.DailyOverviewDTO;
import com.eriksgda.letterrip.model.game.dto.DailyState;
import com.eriksgda.letterrip.model.game.dto.GameResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameStatus;
import com.eriksgda.letterrip.model.game.dto.GuessResultDTO;
import com.eriksgda.letterrip.model.user.User;
import com.eriksgda.letterrip.repositories.DailyBonusRepository;
import com.eriksgda.letterrip.repositories.DailyChallengeRepository;
import com.eriksgda.letterrip.repositories.GameRepository;
import com.eriksgda.letterrip.repositories.GameSessionRepository;
import com.eriksgda.letterrip.repositories.UserRepository;
import com.eriksgda.letterrip.services.AchievementService;
import com.eriksgda.letterrip.services.GameWordBank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GameServiceImplTest {

    private static final ZoneId GAME_ZONE = ZoneId.of("America/Sao_Paulo");

    private UserRepository userRepository;
    private GameRepository gameRepository;
    private GameSessionRepository gameSessionRepository;
    private DailyChallengeRepository dailyChallengeRepository;
    private DailyBonusRepository dailyBonusRepository;
    private AchievementService achievementService;
    private GameWordBank wordBank;
    private GameServiceImpl service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        gameRepository = mock(GameRepository.class);
        gameSessionRepository = mock(GameSessionRepository.class);
        dailyChallengeRepository = mock(DailyChallengeRepository.class);
        dailyBonusRepository = mock(DailyBonusRepository.class);
        achievementService = mock(AchievementService.class);
        wordBank = mock(GameWordBank.class);

        service = new GameServiceImpl(
                userRepository,
                gameRepository,
                gameSessionRepository,
                dailyChallengeRepository,
                dailyBonusRepository,
                achievementService,
                wordBank
        );
        ReflectionTestUtils.setField(service, "dailyLengths", List.of(5, 7, 11, 13));
        ReflectionTestUtils.setField(service, "gameZone", GAME_ZONE);

        when(gameRepository.saveAndFlush(any(Game.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(achievementService.applyGameResult(any(User.class), any(Game.class))).thenReturn(List.of());
        when(dailyBonusRepository.insertIfAbsent(any(), any(), any(), anyString(), anyLong())).thenReturn(0);
        when(gameRepository.findByPlayer_IdAndModeAndChallengeDate(any(), any(), any())).thenReturn(List.of());
        when(wordBank.contains(anyString())).thenReturn(true);
        when(wordBank.normalizeGuess(anyString(), anyInt()))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private User player(long totalPoints) {
        return User.builder()
                .id(UUID.randomUUID())
                .username("player1")
                .totalPoints(totalPoints)
                .build();
    }

    private GameSession session(User player, String word, GameMode mode, List<String> guesses) {
        return GameSession.builder()
                .id(UUID.randomUUID())
                .player(player)
                .word(word)
                .guesses(new ArrayList<>(guesses))
                .mode(mode)
                .build();
    }

    private Game dailyGame(User player, int length, GameStatus status) {
        return Game.builder()
                .id(UUID.randomUUID())
                .player(player)
                .word("word")
                .points(0L)
                .status(status)
                .tries(0)
                .guesses(List.of())
                .mode(GameMode.DAILY)
                .challengeDate(LocalDate.now(GAME_ZONE))
                .challengeLength(length)
                .build();
    }

    @Test
    void freeGiveUpScoresZeroPointsAndZeroNormalizedScore() {
        User player = player(500L);
        GameSession gameSession = session(player, "casas", GameMode.FREE, List.of());
        when(gameSessionRepository.findByIdAndPlayer_Id(gameSession.getId(), player.getId()))
                .thenReturn(Optional.of(gameSession));

        GameResponseDTO result = service.giveUp(player.getId(), gameSession.getId());

        ArgumentCaptor<Game> savedGame = ArgumentCaptor.forClass(Game.class);
        verify(gameRepository).saveAndFlush(savedGame.capture());
        assertThat(savedGame.getValue().getStatus()).isEqualTo(GameStatus.GIVE_UP);
        assertThat(savedGame.getValue().getPoints()).isZero();
        assertThat(savedGame.getValue().getNormalizedScore()).isZero();
        assertThat(result.points()).isZero();
        assertThat(result.status()).isEqualTo(GameStatus.GIVE_UP);
        assertThat(player.getTotalPoints()).isEqualTo(500L);
        verify(gameSessionRepository).delete(gameSession);
    }

    @Test
    void dailyGiveUpScoresZeroPointsAndZeroNormalizedScore() {
        User player = player(500L);
        GameSession gameSession = session(player, "casas", GameMode.DAILY, List.of());
        gameSession.setChallengeDate(LocalDate.now(GAME_ZONE));
        gameSession.setChallengeLength(5);
        when(gameSessionRepository.findByIdAndPlayer_Id(gameSession.getId(), player.getId()))
                .thenReturn(Optional.of(gameSession));

        GameResponseDTO result = service.giveUp(player.getId(), gameSession.getId());

        ArgumentCaptor<Game> savedGame = ArgumentCaptor.forClass(Game.class);
        verify(gameRepository).saveAndFlush(savedGame.capture());
        assertThat(savedGame.getValue().getMode()).isEqualTo(GameMode.DAILY);
        assertThat(savedGame.getValue().getStatus()).isEqualTo(GameStatus.GIVE_UP);
        assertThat(savedGame.getValue().getPoints()).isZero();
        assertThat(savedGame.getValue().getNormalizedScore()).isZero();
        assertThat(result.points()).isZero();
        assertThat(player.getTotalPoints()).isEqualTo(500L);
    }

    @Test
    void firstTryWinKeepsExistingPointsFormula() {
        User player = player(0L);
        GameSession gameSession = session(player, "casas", GameMode.FREE, List.of());
        when(gameSessionRepository.findByIdAndPlayer_Id(gameSession.getId(), player.getId()))
                .thenReturn(Optional.of(gameSession));

        GuessResultDTO guessResult = service.submitGuess(player.getId(), gameSession.getId(), "casas");

        ArgumentCaptor<Game> savedGame = ArgumentCaptor.forClass(Game.class);
        verify(gameRepository).saveAndFlush(savedGame.capture());
        assertThat(guessResult.finished()).isTrue();
        assertThat(guessResult.result().status()).isEqualTo(GameStatus.WIN);
        assertThat(guessResult.result().points()).isEqualTo(550L);
        assertThat(savedGame.getValue().getPoints()).isEqualTo(550L);
        assertThat(savedGame.getValue().getNormalizedScore()).isEqualTo(10000);
        assertThat(player.getTotalPoints()).isEqualTo(550L);
    }

    @Test
    void winOnThirdTryKeepsExistingPointsFormula() {
        User player = player(0L);
        GameSession gameSession = session(player, "casas", GameMode.FREE, List.of("aaaaa", "bbbbb"));
        when(gameSessionRepository.findByIdAndPlayer_Id(gameSession.getId(), player.getId()))
                .thenReturn(Optional.of(gameSession));

        GuessResultDTO guessResult = service.submitGuess(player.getId(), gameSession.getId(), "casas");

        ArgumentCaptor<Game> savedGame = ArgumentCaptor.forClass(Game.class);
        verify(gameRepository).saveAndFlush(savedGame.capture());
        assertThat(guessResult.result().status()).isEqualTo(GameStatus.WIN);
        assertThat(guessResult.result().points()).isEqualTo(400L);
        assertThat(savedGame.getValue().getNormalizedScore()).isEqualTo(7273);
    }

    @Test
    void defeatKeepsExistingBasePoints() {
        User player = player(0L);
        GameSession gameSession = session(player, "casas", GameMode.FREE,
                List.of("aaaaa", "bbbbb", "ccccc", "ddddd"));
        when(gameSessionRepository.findByIdAndPlayer_Id(gameSession.getId(), player.getId()))
                .thenReturn(Optional.of(gameSession));

        GuessResultDTO guessResult = service.submitGuess(player.getId(), gameSession.getId(), "eeeee");

        ArgumentCaptor<Game> savedGame = ArgumentCaptor.forClass(Game.class);
        verify(gameRepository).saveAndFlush(savedGame.capture());
        assertThat(guessResult.finished()).isTrue();
        assertThat(guessResult.result().status()).isEqualTo(GameStatus.DEFEAT);
        assertThat(guessResult.result().points()).isEqualTo(125L);
        assertThat(savedGame.getValue().getPoints()).isEqualTo(125L);
        assertThat(savedGame.getValue().getNormalizedScore()).isEqualTo(2273);
        assertThat(player.getTotalPoints()).isEqualTo(125L);
    }

    @Test
    void defeatKeepsDifficultyBonusForShortAndLongWords() {
        User player = player(0L);
        GameSession shortGame = session(player, "abc", GameMode.FREE, List.of("ddd", "eee"));
        when(gameSessionRepository.findByIdAndPlayer_Id(shortGame.getId(), player.getId()))
                .thenReturn(Optional.of(shortGame));

        GuessResultDTO shortResult = service.submitGuess(player.getId(), shortGame.getId(), "fff");
        assertThat(shortResult.result().status()).isEqualTo(GameStatus.DEFEAT);
        assertThat(shortResult.result().points()).isEqualTo(375L);

        GameSession longGame = session(player, "abcdefghijklm", GameMode.FREE,
                List.of("aaaaaaaaaaaaa", "bbbbbbbbbbbbb", "ccccccccccccc", "ddddddddddddd",
                        "eeeeeeeeeeeee", "fffffffffffff", "ggggggggggggg", "hhhhhhhhhhhhh",
                        "iiiiiiiiiiiii", "jjjjjjjjjjjjj", "kkkkkkkkkkkkk", "lllllllllllll"));
        when(gameSessionRepository.findByIdAndPlayer_Id(longGame.getId(), player.getId()))
                .thenReturn(Optional.of(longGame));

        GuessResultDTO longResult = service.submitGuess(player.getId(), longGame.getId(), "mmmmmmmmmmmmm");
        assertThat(longResult.result().status()).isEqualTo(GameStatus.DEFEAT);
        assertThat(longResult.result().points()).isEqualTo(625L);
    }

    @Test
    void givingUpLastDailyDoesNotAwardAllDailiesBonus() {
        User player = player(500L);
        LocalDate today = LocalDate.now(GAME_ZONE);
        GameSession gameSession = session(player, "abcdefghijklm", GameMode.DAILY, List.of());
        gameSession.setChallengeDate(today);
        gameSession.setChallengeLength(13);
        when(gameSessionRepository.findByIdAndPlayer_Id(gameSession.getId(), player.getId()))
                .thenReturn(Optional.of(gameSession));
        when(gameRepository.findByPlayer_IdAndModeAndChallengeDate(player.getId(), GameMode.DAILY, today))
                .thenReturn(List.of(
                        dailyGame(player, 5, GameStatus.WIN),
                        dailyGame(player, 7, GameStatus.DEFEAT),
                        dailyGame(player, 11, GameStatus.WIN),
                        dailyGame(player, 13, GameStatus.GIVE_UP)
                ));

        GameResponseDTO result = service.giveUp(player.getId(), gameSession.getId());

        assertThat(result.points()).isZero();
        assertThat(result.bonuses()).isEmpty();
        assertThat(player.getTotalPoints()).isEqualTo(500L);
        verify(dailyBonusRepository, never()).insertIfAbsent(
                any(), any(), any(), eq(DailyBonusType.ALL_DAILIES.name()), anyLong());
    }

    @Test
    void winningLastDailyAwardsAllDailiesBonus() {
        User player = player(0L);
        LocalDate today = LocalDate.now(GAME_ZONE);
        GameSession gameSession = session(player, "abcdefghijklm", GameMode.DAILY, List.of());
        gameSession.setChallengeDate(today);
        gameSession.setChallengeLength(13);
        when(gameSessionRepository.findByIdAndPlayer_Id(gameSession.getId(), player.getId()))
                .thenReturn(Optional.of(gameSession));
        when(gameRepository.findByPlayer_IdAndModeAndChallengeDate(player.getId(), GameMode.DAILY, today))
                .thenReturn(List.of(
                        dailyGame(player, 5, GameStatus.WIN),
                        dailyGame(player, 7, GameStatus.DEFEAT),
                        dailyGame(player, 11, GameStatus.WIN),
                        dailyGame(player, 13, GameStatus.WIN)
                ));
        when(dailyBonusRepository.insertIfAbsent(
                any(), any(), any(), eq(DailyBonusType.ALL_DAILIES.name()), anyLong()))
                .thenReturn(1);

        GuessResultDTO guessResult = service.submitGuess(player.getId(), gameSession.getId(), "abcdefghijklm");

        assertThat(guessResult.result().points()).isEqualTo(1850L);
        assertThat(guessResult.result().bonuses())
                .extracting(DailyBonusAwardDTO::type, DailyBonusAwardDTO::points)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(DailyBonusType.ALL_DAILIES, 150L));
        assertThat(player.getTotalPoints()).isEqualTo(2000L);
    }

    @Test
    void defeatingLastDailyAwardsAllDailiesBonus() {
        ReflectionTestUtils.setField(service, "dailyLengths", List.of(3));
        User player = player(0L);
        LocalDate today = LocalDate.now(GAME_ZONE);
        GameSession gameSession = session(player, "abc", GameMode.DAILY, List.of("ddd", "eee"));
        gameSession.setChallengeDate(today);
        gameSession.setChallengeLength(3);
        when(gameSessionRepository.findByIdAndPlayer_Id(gameSession.getId(), player.getId()))
                .thenReturn(Optional.of(gameSession));
        when(gameRepository.findByPlayer_IdAndModeAndChallengeDate(player.getId(), GameMode.DAILY, today))
                .thenReturn(List.of(dailyGame(player, 3, GameStatus.DEFEAT)));
        when(dailyBonusRepository.insertIfAbsent(
                any(), any(), any(), eq(DailyBonusType.ALL_DAILIES.name()), anyLong()))
                .thenReturn(1);

        GuessResultDTO guessResult = service.submitGuess(player.getId(), gameSession.getId(), "fff");

        assertThat(guessResult.result().status()).isEqualTo(GameStatus.DEFEAT);
        assertThat(guessResult.result().points()).isEqualTo(375L);
        assertThat(guessResult.result().bonuses())
                .extracting(DailyBonusAwardDTO::type, DailyBonusAwardDTO::points)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(DailyBonusType.ALL_DAILIES, 150L));
        assertThat(player.getTotalPoints()).isEqualTo(525L);
    }

    @Test
    void dailyOverviewCompletedCountExcludesGiveUps() {
        LocalDate today = LocalDate.now(GAME_ZONE);
        ReflectionTestUtils.setField(service, "dailyStartDate", today);
        ReflectionTestUtils.setField(service, "dailyWordPools", Map.of(
                5, List.of("casas"),
                7, List.of("palavra"),
                11, List.of("computador1"),
                13, List.of("abcdefghijklm")
        ));
        User player = player(0L);
        when(gameRepository.findByPlayer_IdAndModeAndChallengeDate(player.getId(), GameMode.DAILY, today))
                .thenReturn(List.of(
                        dailyGame(player, 5, GameStatus.WIN),
                        dailyGame(player, 7, GameStatus.GIVE_UP),
                        dailyGame(player, 11, GameStatus.DEFEAT)
                ));
        when(gameSessionRepository.findByPlayer_IdAndModeAndChallengeDate(player.getId(), GameMode.DAILY, today))
                .thenReturn(List.of());
        when(dailyBonusRepository.findAllByPlayer_IdAndBonusDate(player.getId(), today))
                .thenReturn(List.of());

        DailyOverviewDTO overview = service.getDailyOverview(player.getId());

        assertThat(overview.bonuses().completedDailies()).isEqualTo(2);
        assertThat(overview.bonuses().totalDailies()).isEqualTo(4);
        assertThat(overview.dailies())
                .filteredOn(daily -> daily.length() == 7)
                .extracting(daily -> daily.state())
                .containsExactly(DailyState.FINISHED);
    }
}
