package edu.campusone.ui.components;

/**
 * A combo-box item that carries a typed value while displaying a friendly
 * label. {@code value == null} is useful for optional choices such as
 * "Unassigned".
 */
public final class Option<T> {
    private final T value;
    private final String label;

    public Option(T value, String label) {
        this.value = value;
        this.label = label;
    }

    public static <T> Option<T> of(T value, String label) {
        return new Option<>(value, label);
    }

    public T getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Option<?> that)) {
            return false;
        }
        return java.util.Objects.equals(value, that.value) && java.util.Objects.equals(label, that.label);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(value, label);
    }
}
