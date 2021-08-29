import java.util.Objects;

public class Member {
    public static final int DEFAULT_MAX_LOANS = 3;

    private final String memberId;
    private final String fullName;
    private final String email;
    private final int maxLoans;
    private int activeLoanCount;

    public Member(String memberId, String fullName, String email, int maxLoans, int activeLoanCount) {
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
        this.memberId = memberId.trim().toUpperCase();
        this.fullName = fullName.trim();
        this.email = email.trim();
        this.maxLoans = maxLoans;
        this.activeLoanCount = activeLoanCount;
    }

    public Member(String memberId, String fullName, String email) {
        this(memberId, fullName, email, DEFAULT_MAX_LOANS, 0);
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
