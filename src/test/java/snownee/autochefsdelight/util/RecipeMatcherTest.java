package snownee.autochefsdelight.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class RecipeMatcherTest {

	private static final Predicate<String> APPLE = item -> item.equals("apple");
	private static final Predicate<String> BREAD = item -> item.equals("bread");
	private static final Predicate<String> APPLE_OR_BREAD = item -> item.equals("apple") || item.equals("bread");

	@Test
	void matchesEmptyRecipeWithEmptyInventory() {
		RecipeMatcher<String> matcher = matchPresent(List.of(), new int[0], List.of());

		assertInvariants(matcher);
	}

	@Test
	void matchesSingleIngredient() {
		RecipeMatcher<String> matcher = matchPresent(List.of("apple"), capacities(1), List.of(APPLE));

		assertEquals(1, matcher.inputUsed[0]);
		assertArrayEquals(new int[]{0}, testAssignments(matcher));
		assertInvariants(matcher);
	}

	@Test
	void matchesIngredientsIndependentlyOfOrder() {
		RecipeMatcher<String> matcher = matchPresent(List.of("apple", "bread"), capacities(1, 1), List.of(BREAD, APPLE));

		assertArrayEquals(new int[]{1, 0}, testAssignments(matcher));
		assertInvariants(matcher);
	}

	@Test
	void matchesSeveralTestsAgainstTheSameStackUpToCapacity() {
		RecipeMatcher<String> matcher = matchPresent(List.of("apple"), capacities(2), List.of(APPLE, APPLE));

		assertEquals(2, matcher.inputUsed[0]);
		assertArrayEquals(new int[]{0, 0}, testAssignments(matcher));
		assertInvariants(matcher);
	}

	@Test
	void rejectsWhenCapacityIsExhausted() {
		assertTrue(findMatches(List.of("apple"), capacities(1), List.of(APPLE, APPLE)).isEmpty());
	}

	@Test
	void rejectsWhenAnIngredientHasNoCandidate() {
		assertTrue(findMatches(List.of("apple"), capacities(1), List.of(BREAD)).isEmpty());
	}

	@Test
	void rejectsWhenTotalCapacityIsTooSmall() {
		assertTrue(findMatches(List.of("apple", "bread"), capacities(1, 1), List.of(APPLE, APPLE, BREAD)).isEmpty());
	}

	@Test
	void rejectsInventoryEntryThatMatchesNoIngredient() {
		// Even an unused input must be able to satisfy at least one ingredient.
		assertTrue(findMatches(List.of("apple", "stone"), capacities(1, 1), List.of(APPLE)).isEmpty());
	}

	@Test
	void rejectsTestsWithoutInputs() {
		assertTrue(findMatches(List.of(), capacities(), List.of(APPLE)).isEmpty());
	}

	@Test
	void backtracksToCoverAConstrainedIngredient() {
		// A greedy assignment would give the apple to the first test and leave the apple-only test unsatisfied.
		RecipeMatcher<String> matcher = matchPresent(List.of("apple", "bread"), capacities(1, 1), List.of(APPLE_OR_BREAD, APPLE));

		assertArrayEquals(new int[]{1, 0}, testAssignments(matcher));
		assertInvariants(matcher);
	}

	@Test
	void matchesAcrossMultipleStacks() {
		RecipeMatcher<String> matcher = matchPresent(List.of("apple", "apple", "bread"), capacities(1, 1, 1), List.of(APPLE, BREAD, APPLE));

		assertInvariants(matcher);
	}

	@Test
	void keepsInputIndexesProvidedByCaller() {
		int[] indexes = {4, 9};
		Optional<RecipeMatcher<String>> result = RecipeMatcher.findMatches(
				List.of("apple", "bread"),
				List.of(APPLE, BREAD),
				capacities(1, 1),
				indexes);

		assertTrue(result.isPresent());
		assertArrayEquals(indexes, result.get().inputIndexes);
	}

	@Test
	void agreesWithBruteForceOnSmallInventories() {
		String[] values = {"apple", "bread", "egg"};
		Random random = new Random(0x5EED);
		for (int iteration = 0; iteration < 250; iteration++) {
			int inputCount = random.nextInt(4);
			List<String> inputs = new ArrayList<>();
			int[] capacities = new int[inputCount];
			for (int i = 0; i < inputCount; i++) {
				inputs.add(values[random.nextInt(values.length)]);
				capacities[i] = random.nextInt(3);
			}

			int testCount = random.nextInt(4);
			List<Predicate<String>> tests = new ArrayList<>();
			for (int i = 0; i < testCount; i++) {
				boolean[] accepted = new boolean[values.length];
				for (int v = 0; v < values.length; v++) {
					accepted[v] = random.nextBoolean();
				}
				tests.add(item -> {
					for (int v = 0; v < values.length; v++) {
						if (accepted[v] && values[v].equals(item)) {
							return true;
						}
					}
					return false;
				});
			}

			boolean expected = bruteForceMatches(inputs, capacities, tests);
			Optional<RecipeMatcher<String>> result = findMatches(inputs, capacities, tests);
			String message = "case " + iteration + ": inputs=" + inputs + ", capacities=" + Arrays.toString(capacities) + ", tests=" + testCount;
			assertEquals(expected, result.isPresent(), message);
			result.ifPresent(RecipeMatcherTest::assertInvariants);
		}
	}

	private static Optional<RecipeMatcher<String>> findMatches(List<String> inputs, int[] capacities, List<Predicate<String>> tests) {
		return RecipeMatcher.findMatches(inputs, tests, capacities, IntStream.range(0, inputs.size()).toArray());
	}

	private static RecipeMatcher<String> matchPresent(List<String> inputs, int[] capacities, List<Predicate<String>> tests) {
		Optional<RecipeMatcher<String>> result = findMatches(inputs, capacities, tests);
		assertTrue(result.isPresent(), "expected a successful match");
		return result.get();
	}

	private static int[] capacities(int... values) {
		return values;
	}

	private static int[] testAssignments(RecipeMatcher<?> matcher) {
		int[] assignments = new int[matcher.tests.size()];
		Arrays.fill(assignments, -1);
		for (int input = 0; input < matcher.inputs.size(); input++) {
			for (int slot = 0; slot < matcher.inputUsed[input]; slot++) {
				int test = matcher.use[input][slot];
				if (assignments[test] != -1) {
					fail("test " + test + " is assigned to both input " + assignments[test] + " and input " + input);
				}
				assignments[test] = input;
			}
		}
		return assignments;
	}

	private static <T> void assertInvariants(RecipeMatcher<T> matcher) {
		int inputCount = matcher.inputs.size();
		assertEquals(inputCount, matcher.inputUsed.length);
		assertEquals(inputCount, matcher.inputCapacity.length);
		assertEquals(inputCount, matcher.inputIndexes.length);
		assertEquals(inputCount, matcher.use.length);

		int assigned = 0;
		for (int input = 0; input < inputCount; input++) {
			assertEquals(matcher.tests.size(), matcher.use[input].length);
			assertTrue(matcher.inputUsed[input] >= 0);
			assertTrue(matcher.inputUsed[input] <= matcher.inputCapacity[input]);
			assigned += matcher.inputUsed[input];
		}
		assertEquals(matcher.tests.size(), assigned);

		int[] assignments = testAssignments(matcher);
		for (int test = 0; test < assignments.length; test++) {
			int input = assignments[test];
			assertTrue(input >= 0, "test " + test + " is not assigned");
			assertTrue(matcher.tests.get(test).test(matcher.inputs.get(input)),
					"test " + test + " is assigned to incompatible input " + input);
		}
	}

	private static boolean bruteForceMatches(List<String> inputs, int[] capacities, List<Predicate<String>> tests) {
		for (String input : inputs) {
			boolean matched = false;
			for (Predicate<String> test : tests) {
				if (test.test(input)) {
					matched = true;
					break;
				}
			}
			if (!matched) {
				return false;
			}
		}
		return assignTests(inputs, capacities, tests, new int[inputs.size()], 0);
	}

	private static boolean assignTests(List<String> inputs, int[] capacities, List<Predicate<String>> tests, int[] used, int testIndex) {
		if (testIndex == tests.size()) {
			return true;
		}
		for (int input = 0; input < inputs.size(); input++) {
			if (used[input] >= capacities[input] || !tests.get(testIndex).test(inputs.get(input))) {
				continue;
			}
			used[input]++;
			if (assignTests(inputs, capacities, tests, used, testIndex + 1)) {
				return true;
			}
			used[input]--;
		}
		return false;
	}
}
