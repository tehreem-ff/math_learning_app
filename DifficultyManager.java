package com.mathapp.service;

import com.mathapp.model.Answer;

import java.util.List;
import java.util.logging.Logger;

// <<<<<<<<  rules  >>>>>>>>

 // last 3 answers all correct: increase difficulty by 1
 // last 2 answers all incorrect: decrease difficulty by 1
 // anything else: current difficulty

public class DifficultyManager {



    private static final Logger LOGGER =
            Logger.getLogger(DifficultyManager.class.getName());

    public static final int MIN_DIFFICULTY = 1;
    public static final int MAX_DIFFICULTY = 5;


    private static final int CORRECT_STREAK_THRESHOLD   = 3;


    private static final int INCORRECT_STREAK_THRESHOLD = 2;


    public int adjust(List<Answer> history, int currentDifficulty) {
        validateDifficulty(currentDifficulty);

        if (history == null || history.isEmpty()) {
            LOGGER.fine("No answer history — keeping difficulty at " + currentDifficulty);
            return currentDifficulty;
        }

        AdjustmentReason reason;
        int newDifficulty = currentDifficulty;

        if (lastNAllCorrect(history, CORRECT_STREAK_THRESHOLD)) {
            newDifficulty = increase(currentDifficulty);
            reason        = AdjustmentReason.CORRECT_STREAK;

        } else if (lastNAllIncorrect(history, INCORRECT_STREAK_THRESHOLD)) {
            newDifficulty = decrease(currentDifficulty);
            reason        = AdjustmentReason.INCORRECT_STREAK;

        } else {
            reason = AdjustmentReason.NO_CHANGE;
        }

        log(reason, currentDifficulty, newDifficulty, history.size());
        return newDifficulty;
    }


    private boolean lastNAllCorrect(List<Answer> history, int n) {
        if (history.size() < n) return false;

        List<Answer> tail = lastN(history, n);
        return tail.stream().allMatch(Answer::isCorrect);
    }


    private boolean lastNAllIncorrect(List<Answer> history, int n) {
        if (history.size() < n) return false;

        List<Answer> tail = lastN(history, n);
        return tail.stream().noneMatch(Answer::isCorrect);
    }


    private List<Answer> lastN(List<Answer> history, int n) {
        int fromIndex = history.size() - n;
        return history.subList(fromIndex, history.size());
    }


    private int increase(int current) {
        return Math.min(current + 1, MAX_DIFFICULTY);
    }


    private int decrease(int current) {
        return Math.max(current - 1, MIN_DIFFICULTY);
    }


    public AdjustmentResult adjustWithReason(List<Answer> history,
                                             int currentDifficulty) {
        validateDifficulty(currentDifficulty);

        if (history == null || history.isEmpty()) {
            return new AdjustmentResult(
                    currentDifficulty,
                    currentDifficulty,
                    AdjustmentReason.NO_CHANGE
            );
        }

        AdjustmentReason reason;
        int newDifficulty;

        if (lastNAllCorrect(history, CORRECT_STREAK_THRESHOLD)) {
            newDifficulty = increase(currentDifficulty);
            reason        = AdjustmentReason.CORRECT_STREAK;

        } else if (lastNAllIncorrect(history, INCORRECT_STREAK_THRESHOLD)) {
            newDifficulty = decrease(currentDifficulty);
            reason        = AdjustmentReason.INCORRECT_STREAK;

        } else {
            newDifficulty = currentDifficulty;
            reason        = AdjustmentReason.NO_CHANGE;
        }

        log(reason, currentDifficulty, newDifficulty, history.size());
        return new AdjustmentResult(currentDifficulty, newDifficulty, reason);
    }



    private void validateDifficulty(int difficulty) {
        if (difficulty < MIN_DIFFICULTY || difficulty > MAX_DIFFICULTY) {
            throw new IllegalArgumentException(
                    "Difficulty must be between "
                            + MIN_DIFFICULTY + " and " + MAX_DIFFICULTY
                            + ", got: " + difficulty);
        }
    }



    private void log(AdjustmentReason reason,
                     int              from,
                     int              to,
                     int              historySize) {
        switch (reason) {
            case CORRECT_STREAK -> LOGGER.info(
                    "Last " + CORRECT_STREAK_THRESHOLD
                            + " answers correct → difficulty "
                            + from + " → " + to);

            case INCORRECT_STREAK -> LOGGER.info(
                    "Last " + INCORRECT_STREAK_THRESHOLD
                            + " answers incorrect → difficulty "
                            + from + " → " + to);

            case NO_CHANGE -> LOGGER.fine(
                    "No streak detected (history size: "
                            + historySize + ") — difficulty stays at " + from);
        }
    }




    public enum AdjustmentReason {


        CORRECT_STREAK,


        INCORRECT_STREAK,


        NO_CHANGE
    }


    public static final class AdjustmentResult {

        private final int              previousDifficulty;
        private final int              newDifficulty;
        private final AdjustmentReason reason;

        public AdjustmentResult(int              previousDifficulty,
                                int              newDifficulty,
                                AdjustmentReason reason) {
            this.previousDifficulty = previousDifficulty;
            this.newDifficulty      = newDifficulty;
            this.reason             = reason;
        }

        public boolean changed() {
            return previousDifficulty != newDifficulty;
        }


        public String toUserMessage() {
            return switch (reason) {
                case CORRECT_STREAK   -> changed()
                        ? "Bravo! Difficulty increased to level " + newDifficulty + "."
                        : "You're already at maximum difficulty. Stop aura farming -_-";

                case INCORRECT_STREAK -> changed()
                        ? "No worries — difficulty decreased to level " + newDifficulty + "."
                        : "LOCK IN. You're already at minimum difficulty";

                case NO_CHANGE        -> "";
            };
        }

        // Getters
        public int              getPreviousDifficulty() { return previousDifficulty; }
        public int              getNewDifficulty()      { return newDifficulty;      }
        public AdjustmentReason getReason()             { return reason;             }

        @Override
        public String toString() {
            return "AdjustmentResult{" +
                    previousDifficulty + " → " + newDifficulty +
                    " (" + reason + ")}";
        }
    }
}