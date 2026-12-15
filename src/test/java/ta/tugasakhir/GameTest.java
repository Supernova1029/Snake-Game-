package ta.tugasakhir;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GameTest {

    private Game game;
    private final List<Food> eaten = new ArrayList<>();
    private int gameOvers;

    @BeforeEach
    void setUp() {
        game = new Game(new Random(42));
        game.setListener(new Game.Listener() {
            @Override
            public void foodEaten(Food food) {
                eaten.add(food);
            }

            @Override
            public void gameOver() {
                gameOvers++;
            }
        });
        game.start();
        // Papan kosong, supaya tes tidak bergantung pada letak acak
        game.rocks().clear();
        game.foods().clear();
    }

    private void step() {
        game.update(game.stepDuration());
    }

    private void assertHeadAt(int x, int y) {
        assertTrue(game.head().at(x, y), "head should be at " + x + "," + y
                + " but is at " + game.head().x + "," + game.head().y);
    }

    @Test
    void startsWithThreeSegmentsFacingRight() {
        assertEquals(Game.State.PLAYING, game.state());
        assertEquals(Direction.RIGHT, game.direction());
        assertEquals(3, game.length());
        assertHeadAt(5, 7);
        assertEquals(0, game.score());
        assertEquals(1, game.level());
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void newBoardHasRocksAndFoodAwayFromTheSnake(long seed) {
        Game fresh = new Game(new Random(seed));

        assertEquals(Game.INITIAL_ROCKS, fresh.rocks().size());
        assertEquals(2, fresh.foods().size());
        assertEquals(1, fresh.foods().stream().filter(f -> f.special).count());

        Point head = fresh.head();
        for (Point rock : fresh.rocks()) {
            assertTrue(Math.abs(rock.x - head.x) + Math.abs(rock.y - head.y) >= 4, "rock too close to the head");
        }
        List<Point> taken = new ArrayList<>(fresh.snake());
        taken.addAll(fresh.rocks());
        taken.addAll(fresh.foods());
        for (int i = 0; i < taken.size(); i++) {
            for (int j = i + 1; j < taken.size(); j++) {
                Point a = taken.get(i), b = taken.get(j);
                assertFalse(a.at(b.x, b.y), "two things share the cell " + a.x + "," + a.y);
            }
        }
    }

    @Test
    void movesOneCellPerStep() {
        game.update(game.stepDuration() / 2);
        assertHeadAt(5, 7);

        game.update(game.stepDuration() / 2);
        assertHeadAt(6, 7);
        assertEquals(3, game.length());
    }

    @Test
    void doesNotMoveBeforeTheGameStarts() {
        Game ready = new Game(new Random(1));
        ready.update(1);
        assertEquals(Game.State.READY, ready.state());
        assertTrue(ready.head().at(5, 7));
    }

    @Test
    void doesNotMoveWhilePaused() {
        game.togglePause();
        assertEquals(Game.State.PAUSED, game.state());
        game.update(1);
        assertHeadAt(5, 7);

        game.togglePause();
        assertEquals(Game.State.PLAYING, game.state());
    }

    @Test
    void cannotTurnBackIntoItself() {
        game.turn(Direction.LEFT);
        step();
        assertHeadAt(6, 7);
        assertEquals(Direction.RIGHT, game.direction());
    }

    @Test
    void remembersTwoQuickTurnsAndIgnoresMore() {
        game.turn(Direction.UP);
        game.turn(Direction.LEFT);
        game.turn(Direction.DOWN); // antrean sudah penuh

        step();
        assertHeadAt(5, 6);
        step();
        assertHeadAt(4, 6);
        step();
        assertHeadAt(3, 6);
    }

    @Test
    void eatingAnAppleGrowsTheSnakeAndScoresTen() {
        game.foods().add(new Food(6, 7, false));
        step();

        assertEquals(4, game.length());
        assertEquals(10, game.score());
        assertEquals(1, eaten.size());
        assertEquals(1, game.foods().size(), "a new apple should appear");
        assertFalse(game.foods().get(0).special);
    }

    @Test
    void eatingAStarScoresOneHundred() {
        game.foods().add(new Food(6, 7, true));
        step();

        assertEquals(100, game.score());
        assertTrue(game.foods().get(0).special, "a new star should appear");
    }

    @Test
    void levelGoesUpEveryFiveFoodsAndTheSnakeSpeedsUp() {
        for (int i = 1; i <= Game.FOODS_PER_LEVEL; i++) {
            game.foods().clear();
            game.foods().add(new Food(5 + i, 7, false));
            step();
        }
        assertEquals(2, game.level());
        assertEquals(Game.INITIAL_STEP - 0.020, game.stepDuration(), 1e-9);
    }

    @Test
    void speedStopsAtTheFastestStep() {
        Game fast = new Game(new Random(1)) {
            @Override
            int level() {
                return 50;
            }
        };
        assertEquals(Game.FASTEST_STEP, fast.stepDuration(), 1e-9);
    }

    @Test
    void hittingTheWallEndsTheGame() {
        int stepsToWall = Game.WIDTH - 1 - 5;
        for (int i = 0; i < stepsToWall; i++) step();
        assertHeadAt(Game.WIDTH - 1, 7);
        assertEquals(Game.State.PLAYING, game.state());

        step();
        assertEquals(Game.State.GAME_OVER, game.state());
        assertEquals(1, gameOvers);
        assertHeadAt(Game.WIDTH - 1, 7);
    }

    @Test
    void hittingARockEndsTheGame() {
        game.rocks().add(new Point(6, 7));
        step();
        assertEquals(Game.State.GAME_OVER, game.state());
        assertEquals(1, gameOvers);
    }

    @Test
    void hittingItsOwnBodyEndsTheGame() {
        // Ular sepanjang 5 yang berbelok tajam menabrak badannya sendiri
        for (int i = 1; i <= 2; i++) {
            game.foods().clear();
            game.foods().add(new Food(5 + i, 7, false));
            step();
        }
        game.foods().clear();
        game.turn(Direction.UP);
        step();
        game.turn(Direction.LEFT);
        step();
        game.turn(Direction.DOWN);
        step();

        assertEquals(Game.State.GAME_OVER, game.state());
    }

    @Test
    void canMoveIntoTheCellTheTailIsLeaving() {
        game.foods().add(new Food(6, 7, false));
        step();
        game.foods().clear();
        assertEquals(4, game.length());

        game.turn(Direction.UP);
        step();
        game.turn(Direction.LEFT);
        step();
        game.turn(Direction.DOWN);
        step(); // ke kotak ekor

        assertEquals(Game.State.PLAYING, game.state());
        assertHeadAt(5, 7);
    }

    @Test
    void aWarnedRockLandsAfterTheWarning() {
        // Ular berputar di kotak 2x2 supaya bisa bertahan lama tanpa menabrak apa pun
        Direction[] loop = {Direction.UP, Direction.LEFT, Direction.DOWN, Direction.RIGHT};
        boolean warned = false;
        double seconds = 0;
        for (int i = 0; seconds < Game.ROCK_INTERVAL + 1; i++) {
            game.turn(loop[i % loop.length]);
            step();
            seconds += game.stepDuration();
            if (game.warningRock() != null) warned = true;
            assertEquals(Game.State.PLAYING, game.state());
        }

        assertTrue(warned, "a warning should appear before the rock lands");
        assertEquals(1, game.rocks().size());
    }

    @Test
    void readyGivesANewBoardThatWaitsForThePlayer() {
        game.foods().add(new Food(6, 7, false));
        step();
        game.ready();

        assertEquals(Game.State.READY, game.state());
        assertEquals(0, game.score());
        assertEquals(3, game.length());
        game.update(1);
        assertHeadAt(5, 7);
    }

    @Test
    void isFreeKnowsWhatIsSafe() {
        assertTrue(game.isFree(6, 7));
        assertFalse(game.isFree(Game.WIDTH, 7), "outside the board");
        assertFalse(game.isFree(4, 7), "the snake's body");
        assertTrue(game.isFree(3, 7), "the tail moves away on the same step");

        game.rocks().add(new Point(6, 8));
        assertFalse(game.isFree(6, 8), "a rock");
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void autopilotEatsAndStaysAliveForAWhile(long seed) {
        Game demo = new Game(new Random(seed));
        demo.start();
        for (int i = 0; i < 150 && demo.state() == Game.State.PLAYING; i++) {
            Autopilot.steer(demo);
            demo.update(demo.stepDuration());
        }
        assertEquals(Game.State.PLAYING, demo.state(), "the demo snake should survive 150 steps");
        assertTrue(demo.score() > 0, "the demo snake should eat something");
    }

    @Test
    void startingAgainResetsEverything() {
        game.foods().add(new Food(6, 7, true));
        step();
        game.rocks().add(new Point(7, 7));
        step();
        assertEquals(Game.State.GAME_OVER, game.state());

        game.start();
        assertEquals(Game.State.PLAYING, game.state());
        assertEquals(0, game.score());
        assertEquals(3, game.length());
        assertEquals(Direction.RIGHT, game.direction());
        assertHeadAt(5, 7);
    }
}
