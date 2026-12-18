**Created** 2026-12-17 20:52:33 UTC

**Last modified** 2026-12-18 00:20:11 UTC

# Turning torque for a single ghast

## Abstract

A piloted Happy Ghast gets extra turning torque when its blocks shift the centre of mass away from the middle of its body. A balanced load still adds inertia. The extra term vanishes for a balanced load and for a bare ghast.

## Calculation

The owner asked to bring the single-ghast behaviour of `53150b4` to `main`. [Handling](../../src/main/java/io/github/mcchicken811/superhappyghast/inertia/Handling.java) uses that calculation directly with one body at the origin. This keeps the same coefficients and avoids introducing network code. The [original controller](ghast-inertia-design-2026-12-16.md#dynamics) used only the bare ghast's moment for turning strength.

Let $\mathbf c$ be the loaded centre of mass relative to the middle of the ghast, in its own frame. The ghast's offset from that centre is $-\mathbf c$. Both signs give the same matrix because each term multiplies two components. With bare mass $m_0$, bare moment $I_0$ and identity matrix $\mathbf I_3$, the turning strength is

$$
\mathbf K = I_0 \mathbf I_3 + \frac{0.12}{0.25}\,m_0
\left(\|\mathbf c\|^2\mathbf I_3-\mathbf c\mathbf c^T\right).
$$

Fly mode uses the requested and current turn rates and the actual inertia tensor $\mathbf J$ to compute the total torque once per tick.

$$
\boldsymbol\tau = 0.25\,\mathbf K(\boldsymbol\omega_w-\boldsymbol\omega)
+ \boldsymbol\omega \times (\mathbf J\boldsymbol\omega).
$$

The extra part of that torque is

$$
\boldsymbol\tau_{\mathrm{extra}} = 0.12\,m_0
\left(\|\mathbf c\|^2\mathbf I_3-\mathbf c\mathbf c^T\right)
(\boldsymbol\omega_w-\boldsymbol\omega).
$$

Hover steering uses the yaw slowdown $J_{yy}/K_{yy}$. A vertical offset contributes nothing to yaw. The same strength matrix also sets the slowdown for levelling out. The change leaves linear acceleration, top speeds and the inertia tensor itself alone.

## Verification

[HandlingTest](../../src/test/java/io/github/mcchicken811/superhappyghast/inertia/HandlingTest.java) checks the torque vector for a yaw request with an off-centre load, the hover yaw slowdown and a balanced load. For the test's row of 20 planks to one side, the table shows the initial angular acceleration along each requested direction as a percentage of a bare ghast's. Each row uses a separate command from rest.

| Turn | Before | With additional torque |
| --- | ---: | ---: |
| Pitch | 83.3% | 85.0% |
| Yaw | 8.4% | 15.1% |
| Roll | 6.2% | 14.2% |

The comparison uses the same inertia tensor in both columns. Only the second column of results includes the offset term. These percentages describe this build's initial response. The requested top turn rates stay the same.

A direct comparison with the single-ghast controller from `53150b4` gave identical torque, angular acceleration, yaw, tilt and speed slowdowns for 10,000 cases. They used zero to 50 blocks and varied both the requested and current angular velocities.

The [inertia client test](../../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastInertiaClientGameTest.java) checks the centre of mass while turning and levelling out with a plank on one side. It starts recovery when the vertical offset of the centre of mass differs from its upright value by more than 0.7 blocks. A fixed time spent rolling can leave the ghast almost upright, with too little swing to measure.
