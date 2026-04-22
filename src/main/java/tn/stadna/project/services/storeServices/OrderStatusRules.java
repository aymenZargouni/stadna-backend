package tn.stadna.project.services.storeServices;

import tn.stadna.project.entities.store.Order;

/**
 * Linear fulfillment workflow + cancel from early stages.
 */
public final class OrderStatusRules {

    private OrderStatusRules() {
    }

    public static boolean isTerminal(Order.Status s) {
        return s == Order.Status.DELIVERED || s == Order.Status.CANCELLED;
    }

    /** Validates admin-driven transitions (checkout uses {@link Order.Status#PLACED} from {@link Order.Status#CART} separately). */
    public static boolean canTransition(Order.Status from, Order.Status to) {
        if (from == to) {
            return true;
        }
        if (from == null || to == null) {
            return false;
        }
        if (isTerminal(from)) {
            return false;
        }
        if (to == Order.Status.CANCELLED) {
            return from == Order.Status.PLACED
                    || from == Order.Status.CONFIRMED
                    || from == Order.Status.PREPARING;
        }
        return switch (from) {
            case CART -> false;
            case PLACED -> to == Order.Status.CONFIRMED;
            case CONFIRMED -> to == Order.Status.PREPARING;
            case PREPARING -> to == Order.Status.DELIVERED;
            default -> false;
        };
    }
}
