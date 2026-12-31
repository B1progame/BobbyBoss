package dev.bobbyboss.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.bobbyboss.preview.BedrockSim;
import java.util.Random;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

class BedrockMathTest {
    @Test
    void theNewPackMatchesJavaForCompoundRotationsAndTheOldOneDidNot() {
        Random r = new Random(11);
        int oldWrong = 0;
        for (int i = 0; i < 2000; i++) {
            Matrix4f java = new Matrix4f().translation(r.nextFloat() * 4 - 2, r.nextFloat() * 4, r.nextFloat() * 4 - 2)
                    .rotateY(r.nextFloat() * 6.28f).rotateX(r.nextFloat() * 6.28f).rotateZ(r.nextFloat() * 6.28f)
                    .scale(.1f + r.nextFloat(), .1f + r.nextFloat(), .1f + r.nextFloat());
            assertTrue(java.equals(BedrockSim.bedrock(java, BedrockSim.NOW), 1e-3f), "sample " + i);
            if (!java.equals(BedrockSim.bedrock(java, BedrockSim.OLD), 1e-2f)) oldWrong++;
        }
        assertTrue(oldWrong > 1900, "the old signs must show the defect: " + oldWrong);
    }
}
