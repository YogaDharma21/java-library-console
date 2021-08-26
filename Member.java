import java.util.Objects;

public class Member {
    public static final int DEFAULT_MAX_LOANS = 3;

    private final String memberId;
    private final String fullName;
    private final String email;

    public Member(String memberId, String fullName, String email) {
        this.memberId = memberId.trim().toUpperCase();
        this.fullName = fullName.trim();
        this.email = email.trim();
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
