package piscine.moulinette.console.checkers;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Bilan chiffré des missions (option --bilan) : les tests désactivés ou interrompus sont déjà retirés du total. */
class TestLauncherTest {
    @Test
    void tousLesTestsExecutesReussis() {
        assertThat(TestLauncher.count("OK", 3, 3)).isEqualTo("OK\n3/3 tests réussis.\n");
    }

    @Test
    void unTestExecuteSansVerdictManque() {
        assertThat(TestLauncher.count("OK", 2, 3)).isEqualTo("2/3 tests réussis.\nDes tests manquent.\n");
    }

    @Test
    void rienDExecuteResteUnManque() {
        assertThat(TestLauncher.count("EMPTY", 0, 0)).isEqualTo("0/0 tests réussis.\nDes tests manquent.\n");
    }

    @Test
    void lesEchecsSuiventLeBilan() {
        assertThat(TestLauncher.count("✗ somme\n", 1, 2)).isEqualTo("1/2 tests réussis.\n✗ somme\n");
    }
}
