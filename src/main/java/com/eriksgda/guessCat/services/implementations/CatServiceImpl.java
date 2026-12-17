package com.eriksgda.guessCat.services.implementations;

import com.eriksgda.guessCat.exceptions.InvalidCredentialsException;
import com.eriksgda.guessCat.exceptions.InvalidRefreshTokenException;
import com.eriksgda.guessCat.exceptions.UserDoesNotExistException;
import com.eriksgda.guessCat.exceptions.UsernameAlreadyExistException;
import com.eriksgda.guessCat.infra.security.CustomUserDetails;
import com.eriksgda.guessCat.infra.security.TokenService;
import com.eriksgda.guessCat.model.cats.*;
import com.eriksgda.guessCat.model.cats.dto.*;
import com.eriksgda.guessCat.model.game.Game;
import com.eriksgda.guessCat.model.game.dto.GameResponseDTO;
import com.eriksgda.guessCat.model.game.dto.GameStatus;
import com.eriksgda.guessCat.model.game.dto.MatchHistoryResponseDTO;
import com.eriksgda.guessCat.repositories.CatRepository;
import com.eriksgda.guessCat.services.CatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CatServiceImpl implements CatService {

    private static final CatsRoles ROLE = CatsRoles.USER;

    private final CatRepository catRepository;

    private final PasswordEncoder passwordEncoder;

    private final AuthenticationManager authenticationManager;

    private final TokenService tokenService;

    @Autowired
    public CatServiceImpl(CatRepository catRepository,
                          PasswordEncoder passwordEncoder,
                          AuthenticationManager authenticationManager,
                          TokenService tokenService
    ) {
        this.catRepository = catRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    @Override
    public LoginResponseDTO create(RegisterAndLoginDTO data) {
        if (this.catRepository.findByUsername(data.username()).isPresent()){
            throw new UsernameAlreadyExistException();
        }

        String encryptedPassword = this.passwordEncoder.encode(data.password());

        Cat newUser = Cat.builder()
                .username(data.username())
                .password(encryptedPassword)
                .role(ROLE)
                .build();

        this.catRepository.save(newUser);

        return this.authenticate(new RegisterAndLoginDTO(data.username(), data.password()));
    }

    @Override
    public LoginResponseDTO authenticate(RegisterAndLoginDTO data) {
        try {
            var UsernameAndPassword = new UsernamePasswordAuthenticationToken(data.username(), data.password());
            var auth = this.authenticationManager.authenticate(UsernameAndPassword);

            CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();

            var access_token = this.tokenService.generateToken(userDetails.getCat());
            var refresh_token = this.tokenService.generateRefreshToken(userDetails.getCat());

            return new LoginResponseDTO(access_token, refresh_token);
        } catch (Exception e) {
            throw new InvalidCredentialsException();
        }
    }

    @Override
    public LoginResponseDTO refreshToken(RefreshTokenDTO data) {
        String username = this.tokenService.getUsernameFromRefreshToken(data.refresh_token());

        if (username == null) throw new InvalidRefreshTokenException();

        Cat user = catRepository.findByUsername(username)
                .orElseThrow(UserDoesNotExistException::new);

        String access_token = this.tokenService.generateToken(user);
        String refresh_token = this.tokenService.generateRefreshToken(user);

        return new LoginResponseDTO(access_token, refresh_token);
    }

    @Override
    public UpdateResponseDTO update(UpdateDTO data, UUID playerId) {
        Optional<Cat> currentPlayer = this.catRepository.findById(playerId);

        if (currentPlayer.isPresent()) {
            if (this.catRepository.existsByUsername(data.newUsername())) {
                throw new UsernameAlreadyExistException();
            }
            String encryptedPassword = this.passwordEncoder.encode(data.newPassword());

            Cat playerToUpdate = currentPlayer.get();
            playerToUpdate.setUsername(data.newUsername());
            playerToUpdate.setPassword(encryptedPassword);

            Cat user = this.catRepository.save(playerToUpdate);

            String access_token = this.tokenService.generateToken(user);
            String refresh_token = this.tokenService.generateRefreshToken(user);

            return new UpdateResponseDTO("User updated successfully.", access_token, refresh_token);
        }
        throw new InvalidCredentialsException();
    }

    @Override
    public DeleteResponseDTO delete(UUID playerId) {
        Optional<Cat> currentPlayer = this.catRepository.findById(playerId);

        if (currentPlayer.isPresent()) {
            Cat playerToDelete = currentPlayer.get();
            this.catRepository.delete(playerToDelete);

            return new DeleteResponseDTO("User deleted successfully.");
        }
        throw new InvalidCredentialsException();
    }

    @Transactional(readOnly = true)
    @Override
    public MatchHistoryResponseDTO getUserMatchHistory(UUID playerId) {
        Optional<Cat> currentPlayer = this.catRepository.findById(playerId);

        if (currentPlayer.isPresent()) {
            List<GameResponseDTO> userGamesDTO = currentPlayer.get().getHistoric().stream()
                    .map(GameResponseDTO::fromEntity).toList();

            return new MatchHistoryResponseDTO(currentPlayer.get().getUsername(), userGamesDTO);
        }

        throw new InvalidCredentialsException();
    }

    @Override
    public LeaderboardPageDTO getLeaderboard(Pageable pageable) {
        Page<Cat> catsPage = this.catRepository.findAllByOrderByTotalPointsDesc(pageable);

        List<LeaderboardDTO> leaderboard = catsPage.getContent().stream()
                .map((cat) -> {
                    PlayerStatusDTO status = getPlayerStatus(cat.getId());

                    return LeaderboardDTO.build(cat.getUsername(), cat.getTotalPoints(), status);
                }).toList();

        PageDataDTO pagination = PageDataDTO.fromEntity(catsPage);

        return new LeaderboardPageDTO(
                pagination,
                leaderboard
        );
    }


    @Override
    public PlayerStatusDTO getPlayerStatus(UUID playerId) {
        Cat currentPlayer = this.catRepository.findById(playerId)
                .orElseThrow(InvalidCredentialsException::new);

        List<Game> games = currentPlayer.getHistoric();

        int totalGames = games.size();
        int wonGames = (int) games.stream().filter(game -> game.getStatus() == GameStatus.WIN).count();
        int defeatedGames = totalGames - wonGames;
        double winRate = totalGames > 0 ? Math.round((wonGames * 100.0 / totalGames) * 100.0) / 100.0 : 0.0;

        Integer currentRanking = this.catRepository.countByTotalPointsGreaterThan(currentPlayer.getTotalPoints()) + 1;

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
                lastPlayedAt
                );
    }


}
