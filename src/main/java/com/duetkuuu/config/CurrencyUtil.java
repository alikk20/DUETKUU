package com.duetkuuu.config;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

@Component("currencyUtil")
public class CurrencyUtil {

    private static final DecimalFormatSymbols ID_SYMBOLS;

    static {
        ID_SYMBOLS = new DecimalFormatSymbols(Locale.forLanguageTag("id-ID"));
        ID_SYMBOLS.setGroupingSeparator('.');
        ID_SYMBOLS.setDecimalSeparator(',');
    }

    public String formatRupiah(Integer amount) {
        if (amount == null) {
            return "Rp0";
        }
        return formatRupiah(BigDecimal.valueOf(amount));
    }

    public String formatRupiah(BigDecimal amount) {
        if (amount == null) {
            return "Rp0";
        }
        DecimalFormat df = new DecimalFormat("#,##0", ID_SYMBOLS);
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            return "- Rp" + df.format(amount.abs());
        }
        return "Rp" + df.format(amount);
    }

    public String formatSignedRupiah(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) == 0) {
            return "Rp0";
        }
        DecimalFormat df = new DecimalFormat("#,##0", ID_SYMBOLS);
        if (amount.compareTo(BigDecimal.ZERO) > 0) {
            return "+ Rp" + df.format(amount);
        }
        return "- Rp" + df.format(amount.abs());
    }
}
