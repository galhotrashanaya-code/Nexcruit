package utils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Generic helper utility demonstrating Java Generics, Lambda Expressions, and Stream API.
 * Used across modules for reusable filtering and paging without duplicating loop code.
 */
public final class GenericRepository {

    private GenericRepository() {
    }

    /**
     * Filters any collection of objects of type T using a Predicate lambda.
     */
    public static <T> ArrayList<T> filterList(Collection<T> items, Predicate<T> criteria) {
        if (items == null) {
            return new ArrayList<T>();
        }
        if (criteria == null) {
            return new ArrayList<T>(items);
        }
        List<T> filtered = items.stream()
                .filter(criteria)
                .collect(Collectors.toList());
        return new ArrayList<T>(filtered);
    }

    /**
     * Paginates any collection of type T using Stream skip() and limit().
     */
    public static <T> ArrayList<T> paginate(Collection<T> items, int pageNumber, int pageSize) {
        if (items == null || pageSize <= 0 || pageNumber < 1) {
            return new ArrayList<T>();
        }
        long offset = (long) (pageNumber - 1) * pageSize;
        List<T> page = items.stream()
                .skip(offset)
                .limit(pageSize)
                .collect(Collectors.toList());
        return new ArrayList<T>(page);
    }
}
