package ru.lab.studyplanner.ui;

public class UiState {
    public enum Kind { IDLE, LOADING, SUCCESS, ERROR }

    public final Kind kind;
    public final String message;

    private UiState(Kind kind, String message) {
        this.kind = kind;
        this.message = message;
    }

    public static UiState idle() {
        return new UiState(Kind.IDLE, "");
    }

    public static UiState loading() {
        return new UiState(Kind.LOADING, "");
    }

    public static UiState success() {
        return new UiState(Kind.SUCCESS, "");
    }

    public static UiState error(String message) {
        return new UiState(Kind.ERROR, message);
    }
}
