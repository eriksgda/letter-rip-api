package com.eriksgda.letterrip.services.implementations;

import com.eriksgda.letterrip.exceptions.GameNotFoundException;
import com.eriksgda.letterrip.exceptions.InvalidCredentialsException;
import com.eriksgda.letterrip.exceptions.InvalidHistoryRequestException;
import com.eriksgda.letterrip.exceptions.InvalidRefreshTokenException;
import com.eriksgda.letterrip.exceptions.UserDoesNotExistException;
import com.eriksgda.letterrip.exceptions.UsernameAlreadyExistException;
import com.eriksgda.letterrip.infra.security.CustomUserDetails;
import com.eriksgda.letterrip.infra.security.TokenService;
import com.eriksgda.letterrip.model.user.*;
import com.eriksgda.letterrip.model.user.dto.*;
import com.eriksgda.letterrip.model.game.Game;
import com.eriksgda.letterrip.model.game.GameMode;
import com.eriksgda.letterrip.model.game.dto.GameResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameStatus;
import com.eriksgda.letterrip.model.game.dto.GuessDistributionDTO;
import com.eriksgda.letterrip.model.game.dto.MatchDetailResponseDTO;
import com.eriksgda.letterrip.model.game.dto.MatchHistoryResponseDTO;
import com.eriksgda.letterrip.model.game.dto.MatchHistoryStatsDTO;
import com.eriksgda.letterrip.model.game.dto.SubmittedGuessDTO;
import com.eriksgda.letterrip.repositories.GameRepository;
import com.eriksgda.letterrip.repositories.UserRepository;
import com.eriksgda.letterrip.services.GuessEvaluator;
import com.eriksgda.letterrip.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class UserServiceImpl implements UserService {

    private static final UserRoles ROLE = UserRoles.USER;
    private static final int MAX_HISTORY_PAGE_SIZE = 50;

    private final UserRepository userRepository;

    private final GameRepository gameRepository;

    private final PasswordEncoder passwordEncoder;

    private final AuthenticationManager authenticationManager;

    private final TokenService tokenService;

    @Value("${api.game.daily.zone:America/Sao_Paulo}")
    private String gameZone;

    @Autowired
    public UserServiceImpl(UserRepository userRepository,
                          GameRepository gameRepository,
                          PasswordEncoder passwordEncoder,
                          AuthenticationManager authenticationManager,
                          TokenService tokenService
    ) {
        this.userRepository = userRepository;
        this.gameRepository = gameRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    @Override
    public LoginResponseDTO create(RegisterAndLoginDTO data) {
        if (this.userRepository.findByUsername(data.username()).isPresent()){
            throw new UsernameAlreadyExistException();
        }

        String encryptedPassword = this.passwordEncoder.encode(data.password());

        User newUser = User.builder()
                .username(data.username())
                .password(encryptedPassword)
                .role(ROLE)
                .build();

        this.userRepository.save(newUser);

        return this.authenticate(new RegisterAndLoginDTO(data.username(), data.password()));
    }

    @Override
    public LoginResponseDTO authenticate(RegisterAndLoginDTO data) {
        try {
            var UsernameAndPassword = new UsernamePasswordAuthenticationToken(data.username(), data.password());
            var auth = this.authenticationManager.authenticate(UsernameAndPassword);

            CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();

            var access_token = this.tokenService.generateToken(userDetails.getUser());
            var refresh_token = this.tokenService.generateRefreshToken(userDetails.getUser());

            return new LoginResponseDTO(access_token, refresh_token);
        } catch (InternalAuthenticationServiceException e) {
            throw e;
        } catch (AuthenticationException e) {
            throw new InvalidCredentialsException();
        }
    }

    @Override
    public LoginResponseDTO refreshToken(RefreshTokenDTO data) {
        String username = this.tokenService.getUsernameFromRefreshToken(data.refresh_token());

        if (username == null) throw new InvalidRefreshTokenException();

        User user = userRepository.findByUsername(username)
                .orElseThrow(UserDoesNotExistException::new);

        String access_token = this.tokenService.generateToken(user);
        String refresh_token = this.tokenService.generateRefreshToken(user);

        return new LoginResponseDTO(access_token, refresh_token);
    }

    @Override
    public UpdateResponseDTO update(UpdateDTO data, UUID playerId) {
        Optional<User> currentPlayer = this.userRepository.findById(playerId);

        if (currentPlayer.isPresent()) {
            User playerToUpdate = currentPlayer.get();
            if (!data.newUsername().equals(playerToUpdate.getUsername())
                    && this.userRepository.existsByUsername(data.newUsername())) {
                throw new UsernameAlreadyExistException();
            }
            String encryptedPassword = this.passwordEncoder.encode(data.newPassword());

            playerToUpdate.setUsername(data.newUsername());
            playerToUpdate.setPassword(encryptedPassword);

            User user = this.userRepository.save(playerToUpdate);

            String access_token = this.tokenService.generateToken(user);
            String refresh_token = this.tokenService.generateRefreshToken(user);

            return new UpdateResponseDTO("User updated successfully.", access_token, refresh_token);
        }
        throw new InvalidCredentialsException();
    }

    @Override
    public DeleteResponseDTO delete(UUID playerId) {
        Optional<User> currentPlayer = this.userRepository.findById(playerId);

        if (currentPlayer.isPresent()) {
            User playerToDelete = currentPlayer.get();
            this.userRepository.delete(playerToDelete);

            return new DeleteResponseDTO("User deleted successfully.");
        }
        throw new InvalidCredentialsException();
    }

    @Transactional(readOnly = true)
    @Override
    public MatchHistoryResponseDTO getUserMatchHistory(UUID playerId, int page, int size) {
        if (page < 0) {
            throw new InvalidHistoryRequestException("Invalid page.");
        }
        if (size < 1 || size > MAX_HISTORY_PAGE_SIZE) {
            throw new InvalidHistoryRequestException("Invalid page size.");
        }

        User currentPlayer = this.userRepository.findById(playerId)
                .orElseThrow(InvalidCredentialsException::new);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Order.desc("playedIn"), Sort.Order.desc("id"))
        );
        Page<Game> gamePage = this.gameRepository.findByPlayer_Id(playerId, pageable);
        List<GameResponseDTO> userGamesDTO = gamePage.getContent().stream()
                .map(GameResponseDTO::fromEntity)
                .toList();

        List<Game> allGames = this.gameRepository.findAllByPlayer_Id(playerId);
        long totalGames = allGames.size();
        long wins = allGames.stream()
                .filter(game -> game.getStatus() == GameStatus.WIN)
                .count();
        long losses = totalGames - wins;
        int winRate = totalGames > 0 ? (int) Math.round(wins * 100.0 / totalGames) : 0;
        long totalPoints = allGames.stream()
                .mapToLong(game -> game.getPoints() != null ? game.getPoints() : 0L)
                .sum();

        Map<Integer, Long> distributionCounts = new TreeMap<>();
        for (Game game : allGames) {
            if (game.getStatus() == GameStatus.WIN) {
                int tries = game.getTries() != null ? Math.max(1, game.getTries()) : 1;
                distributionCounts.merge(tries, 1L, Long::sum);
            }
        }
        List<GuessDistributionDTO> distribution = distributionCounts.entrySet().stream()
                .map(entry -> new GuessDistributionDTO(entry.getKey(), entry.getValue()))
                .toList();

        MatchHistoryStatsDTO stats = new MatchHistoryStatsDTO(
                totalGames,
                wins,
                losses,
                winRate,
                totalPoints,
                distribution
        );

        return new MatchHistoryResponseDTO(
                currentPlayer.getUsername(),
                PageDataDTO.of(page, size, gamePage.getTotalElements()),
                stats,
                userGamesDTO
        );
    }

    @Transactional(readOnly = true)
    @Override
    public MatchDetailResponseDTO getMatchDetail(UUID playerId, UUID gameId) {
        Game game = this.gameRepository.findByIdAndPlayer_Id(gameId, playerId)
                .orElseThrow(GameNotFoundException::new);

        List<SubmittedGuessDTO> guesses = game.getGuesses() == null
                ? List.of()
                : game.getGuesses().stream()
                        .map(guess -> new SubmittedGuessDTO(
                                guess,
                                GuessEvaluator.evaluate(game.getWord(), guess)
                        ))
                        .toList();

        return new MatchDetailResponseDTO(
                game.getId(),
                game.getWord(),
                game.getStatus(),
                game.getTries(),
                game.getPoints(),
                game.getPlayedIn(),
                game.getMode() != null ? game.getMode() : GameMode.FREE,
                game.getChallengeDate(),
                game.getChallengeLength(),
                guesses
        );
    }

    private int calculateCurrentStreak(Set<LocalDate> winDates, ZoneId zone) {
        if (winDates.isEmpty()) {
            return 0;
        }

        LocalDate date = LocalDate.now(zone);
        if (!winDates.contains(date)) {
            date = date.minusDays(1);
            if (!winDates.contains(date)) {
                return 0;
            }
        }

        int streak = 0;
        while (winDates.contains(date)) {
            streak++;
            date = date.minusDays(1);
        }
        return streak;
    }

    private int calculateLongestStreak(Set<LocalDate> winDates) {
        if (winDates.isEmpty()) {
            return 0;
        }

        List<LocalDate> sortedDates = winDates.stream().sorted().toList();
        int longest = 1;
        int current = 1;

        for (int i = 1; i < sortedDates.size(); i++) {
            if (sortedDates.get(i).equals(sortedDates.get(i - 1).plusDays(1))) {
                current++;
            } else {
                current = 1;
            }
            longest = Math.max(longest, current);
        }
        return longest;
    }

    @Override
    public PlayerStatusDTO getPlayerStatus(UUID playerId) {
        User currentPlayer = this.userRepository.findById(playerId)
                .orElseThrow(InvalidCredentialsException::new);

        List<Game> games = currentPlayer.getHistoric();

        int totalGames = games.size();
        int wonGames = (int) games.stream().filter(game -> game.getStatus() == GameStatus.WIN).count();
        int defeatedGames = totalGames - wonGames;
        double winRate = totalGames > 0 ? Math.round(wonGames * 100.0 / totalGames) : 0.0;

        Set<LocalDate> winDates = new HashSet<>();
        ZoneId zone = ZoneId.of(this.gameZone);
        for (Game game : games) {
            if (game.getStatus() == GameStatus.WIN && game.getPlayedIn() != null) {
                winDates.add(game.getPlayedIn()
                        .atZone(ZoneId.systemDefault())
                        .withZoneSameInstant(zone)
                        .toLocalDate());
            }
        }
        int currentStreak = calculateCurrentStreak(winDates, zone);
        int longestStreak = calculateLongestStreak(winDates);

        String username = currentPlayer.getUsername();
        long rankedAhead = this.userRepository.countRankedAhead(
                currentPlayer.getTotalPoints(),
                username.toLowerCase(Locale.ROOT),
                username
        );
        Integer currentRanking = (int) rankedAhead + 1;

        Integer averageTriesPerGame = totalGames > 0 ? games.stream().mapToInt(Game::getTries).sum() / totalGames : 0;
        Long bestScore = games.stream().mapToLong(Game::getPoints).max().orElse(0L);
        LocalDateTime lastPlayedAt = totalGames > 0 ? games.getLast().getPlayedIn() : null;

        return new PlayerStatusDTO(
                currentPlayer.getUsername(),
                currentPlayer.getTotalPoints(),
                totalGames,
                wonGames,
                defeatedGames,
                winRate,
                currentRanking,
                currentPlayer.getCreatedAt(),
                averageTriesPerGame,
                bestScore,
                lastPlayedAt,
                currentStreak,
                longestStreak
                );
    }


}
