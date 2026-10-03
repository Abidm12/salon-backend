package com.salon.product;

public enum StockMovementType {
    /** New stock received. Quantity is added. */
    STOCK_IN,
    /** Stock used or sold. Quantity is subtracted; cannot go below zero. */
    STOCK_OUT,
    /** Stock-count correction. Quantity is the new total on the shelf. */
    ADJUSTMENT
}
