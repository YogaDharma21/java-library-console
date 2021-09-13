import java.util.Objects;

public class Member {
    public static final int DEFAULT_MAX_LOANS = 3;

    private final String memberId;
    private final String fullName;
    private final String email;
    private final int maxLoans;
    private int activeLoanCount;
    private long unpaidFeesCents;

    public Member(String memberId, String fullName, String email, int maxLoans, int activeLoanCount, long unpaidFeesCents) {
        if (memberId == null || memberId.trim().isEmpty()) {
            throw new IllegalArgumentException("Member ID must not be blank");
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name must not be blank");
        }
        if (email == null || !email.contains("@") || !email.contains(".")) {
            throw new IllegalArgumentException("Valid email address is required");
        }
        if (maxLoans < 1) {
            throw new IllegalArgumentException("maxLoans must be at least 1");
        }
        if (activeLoanCount < 0 || activeLoanCount > maxLoans) {
            throw new IllegalArgumentException("activeLoanCount out of bounds: " + activeLoanCount);
        }
        if (unpaidFeesCents < 0) {
            throw new IllegalArgumentException("Unpaid fees cannot be negative");
        }
        this.memberId = normalizeId(memberId);
        this.fullName = Book.sanitizeField(fullName);
        this.email = Book.sanitizeField(email);
        this.maxLoans = maxLoans;
        this.activeLoanCount = activeLoanCount;
        this.unpaidFeesCents = unpaidFeesCents;
    }

    public Member(String memberId, String fullName, String email) {
        this(memberId, fullName, email, DEFAULT_MAX_LOANS, 0, 0L);
    }

    public Member(String memberId, String fullName, String email, int maxLoans) {
        this(memberId, fullName, email, maxLoans, 0, 0L);
    }

    public static String normalizeId(String rawId) {
        return rawId == null ? "" : rawId.trim().toUpperCase();
    }

    public String getMemberId() {
        return memberId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public int getMaxLoans() {
        return maxLoans;
    }

    public int getActiveLoanCount() {
        return activeLoanCount;
    }

    public boolean canBorrow() {
        return activeLoanCount < maxLoans;
    }

    public void incrementLoans() {
        if (!canBorrow()) {
            throw new IllegalStateException("Member " + memberId + " reached max loan limit");
        }
        activeLoanCount++;
    }

    public void decrementLoans() {
        if (activeLoanCount <= 0) {
            throw new IllegalStateException("Member " + memberId + " has no active loans");
        }
        activeLoanCount--;
    }

    public long getUnpaidFeesCents() {
        return unpaidFeesCents;
    }

    public void addFineCents(long cents) {
        if (cents < 0) {
            throw new IllegalArgumentException("Fine addition cannot be negative");
        }
        unpaidFeesCents += cents;
    }

    public long payFineCents(long paymentCents) {
        if (paymentCents <= 0) {
            throw new IllegalArgumentException("Payment must be greater than zero");
        }
        if (paymentCents > unpaidFeesCents) {
            throw new IllegalArgumentException("Payment exceeds unpaid balance");
        }
        unpaidFeesCents -= paymentCents;
        return unpaidFeesCents;
    }

    public String formatUnpaidFees() {
        long dollars = unpaidFeesCents / 100L;
        long rem = unpaidFeesCents % 100L;
        return "$" + dollars + "." + (rem < 10 ? "0" : "") + rem;
    }

    public String toRecordLine() {
        return String.join("|",
                memberId,
                fullName,
                email,
                Integer.toString(maxLoans),
                Integer.toString(activeLoanCount),
                Long.toString(unpaidFeesCents));
    }

    public static Member fromRecordLine(String line) {
        if (line == null || line.trim().isEmpty()) {
            throw new IllegalArgumentException("Member record line must not be blank");
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length != 6) {
            throw new IllegalArgumentException("Expected 6 pipe fields in member record: " + line);
        }
        int max;
        int active;
        long fees;
        try {
            max = Integer.parseInt(parts[3].trim());
            active = Integer.parseInt(parts[4].trim());
            fees = Long.parseLong(parts[5].trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid numeric field in member record: " + line, ex);
        }
        if (active < 0) {
            throw new IllegalArgumentException("Active loan count cannot be negative");
        }
        return new Member(normalizeId(parts[0]), parts[1], parts[2], max, active, fees);
    }

    public String formatSummary() {
        return String.format("%-8s | %-22s | %-26s | loans %d/%d | fines %s",
                memberId, fullName, email, activeLoanCount, maxLoans, formatUnpaidFees());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Member)) {
            return false;
        }
        Member other = (Member) obj;
        return Objects.equals(memberId, other.memberId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId);
    }
}
