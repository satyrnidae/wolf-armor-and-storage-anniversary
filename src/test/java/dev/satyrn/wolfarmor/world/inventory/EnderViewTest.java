// Checks that the ender view delegates to the player container and decides validity by itself.
package dev.satyrn.wolfarmor.world.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

class EnderViewTest {
	@Test
	void hasTwentySevenSlots() {
		EnderView view = new EnderView(new SimpleContainer(27), new SimpleContainer(1), player -> true);
		assertEquals(27, view.getContainerSize());
	}

	@Test
	void setChangedReachesTheDelegate() {
		AtomicInteger changes = new AtomicInteger();
		SimpleContainer ender = new SimpleContainer(27) {
			@Override
			public void setChanged() {
				changes.incrementAndGet();
			}
		};
		new EnderView(ender, new SimpleContainer(1), player -> true).setChanged();
		assertEquals(1, changes.get());
	}

	@Test
	void emptySlotsComeFromTheDelegate() {
		SimpleContainer ender = new SimpleContainer(27);
		EnderView view = new EnderView(ender, new SimpleContainer(1), player -> true);
		assertSame(ItemStack.EMPTY, view.getItem(5));
		assertTrue(view.isEmpty());
	}

	@Test
	void stillValidUsesTheTestAndNotTheDelegate() {
		SimpleContainer ender = new SimpleContainer(27) {
			@Override
			public boolean stillValid(net.minecraft.world.entity.player.Player player) {
				return false;
			}
		};
		assertTrue(new EnderView(ender, new SimpleContainer(1), player -> true).stillValid(null));
		assertFalse(new EnderView(ender, new SimpleContainer(1), player -> false).stillValid(null));
	}

	@Test
	void openCallsGoToTheSittingContainer() {
		AtomicInteger opens = new AtomicInteger();
		AtomicInteger closes = new AtomicInteger();
		SimpleContainer sitting = new SimpleContainer(1) {
			@Override
			public void startOpen(ContainerUser user) {
				opens.incrementAndGet();
			}

			@Override
			public void stopOpen(ContainerUser user) {
				closes.incrementAndGet();
			}
		};
		EnderView view = new EnderView(new SimpleContainer(27), sitting, player -> true);
		view.startOpen(null);
		view.stopOpen(null);
		assertEquals(1, opens.get());
		assertEquals(1, closes.get());
	}
}
