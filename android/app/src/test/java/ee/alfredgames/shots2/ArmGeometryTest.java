package ee.alfredgames.shots2;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class ArmGeometryTest {
    @Test
    public void playerArmElbowDividesExtendedArmIntoTwoSegments() {
        assertElbowDividesArm(748, 594, 451, 372, -28, 35);
    }

    @Test
    public void rivalArmElbowDividesBothAimingDirections() {
        assertElbowDividesArm(526, 292, 452, 231, 0, 12);
        assertElbowDividesArm(526, 292, 452, 369, 0, 12);
    }

    private void assertElbowDividesArm(float shoulderX, float shoulderY,
                                       float handX, float handY,
                                       float bendX, float bendY) {
        float elbowX = ArmGeometry.elbowX(shoulderX, handX, bendX);
        float elbowY = ArmGeometry.elbowY(shoulderY, handY, bendY);
        double upperArm = Math.hypot(elbowX - shoulderX, elbowY - shoulderY);
        double forearm = Math.hypot(handX - elbowX, handY - elbowY);
        double shoulderToHand = Math.hypot(handX - shoulderX, handY - shoulderY);

        assertTrue("Elbow must lie between shoulder and hand",
                upperArm < shoulderToHand * 0.85);
        assertTrue("Arm segments must remain balanced", forearm < shoulderToHand * 0.85);
        assertTrue("Arm segments must remain visible", upperArm > shoulderToHand * 0.25);
        assertTrue("Arm segments must remain visible", forearm > shoulderToHand * 0.25);
    }
}
