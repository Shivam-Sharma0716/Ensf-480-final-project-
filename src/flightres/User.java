package flightres;
import java.security.*;
import java.security.spec.KeySpec;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.Base64;
import java.util.Objects;
/** One account model for CUSTOMER, AGENT and ADMIN. New accounts have a null ID. */
public final class User {
    private final Integer userId;
    private final String firstName, lastName, email, phone, username, passwordHash, address, role;
    private final boolean promotionSubscribed;
    private User(Integer id, String first, String last, String email, String phone,
                 String username, String hash, String address, String role, boolean subscribed) {
        if (!java.util.List.of("CUSTOMER","ADMIN","AGENT").contains(role))
            throw new IllegalArgumentException("Unknown role");
        this.userId=id; this.firstName=first; this.lastName=last; this.email=email;
        this.phone=phone; this.username=username; this.passwordHash=hash;
        this.address=address; this.role=role;
        this.promotionSubscribed=role.equals("CUSTOMER") && subscribed;
    }
    public static User createCustomer(String first,String last,String email,String phone,String username,String password,String address) {
        return create(first,last,email,phone,username,password,address,"CUSTOMER");
    }
    public static User createAdmin(String first,String last,String email,String phone,String username,String password,String address) {
        return create(first,last,email,phone,username,password,address,"ADMIN");
    }
    public static User createAgent(String first,String last,String email,String phone,String username,String password,String address) {
        return create(first,last,email,phone,username,password,address,"AGENT");
    }
    private static User create(String first,String last,String email,String phone,String username,String password,String address,String role) {
        required(first,"First name"); required(last,"Last name"); required(username,"Username");
        required(password,"Password"); validateEmail(email);
        return new User(null,first.trim(),last.trim(),email.trim(),phone,username.trim(),hash(password),address,role,role.equals("CUSTOMER"));
    }
    /** DAO reconstruction path, not account creation. Existing IDs are loaded, never generated here. */
    static User restore(int id,String first,String last,String email,String phone,String username,String hash,String address,String role,boolean subscribed) {
        if(id<=0) throw new IllegalArgumentException("Saved ID must be positive");
        return new User(id,first,last,email,phone,username,hash,address,role,subscribed);
    }
    public User withProfile(String first,String last,String email,String phone,String username,String address) {
        required(first,"First name");required(last,"Last name");required(username,"Username");validateEmail(email);
        return new User(userId,first.trim(),last.trim(),email.trim(),phone,username.trim(),passwordHash,address,role,promotionSubscribed);
    }
    public User withPromotionSubscription(boolean subscribed) {
        return new User(userId,firstName,lastName,email,phone,username,passwordHash,address,role,subscribed);
    }
    private static void required(String value,String name) {
        if(value==null || value.isBlank()) throw new IllegalArgumentException(name+" is required");
    }
    private static void validateEmail(String email) {
        if(email==null || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
            throw new IllegalArgumentException("Enter a valid email address");
    }
    // Hashing stays here to avoid an extra helper class in this small starter.
    private static String hash(String password) {
        byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);
        return "pbkdf2$120000$"+Base64.getEncoder().encodeToString(salt)+"$"+
            Base64.getEncoder().encodeToString(derive(password,salt,120000));
    }
    private static byte[] derive(String password,byte[] salt,int iterations) {
        PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),salt,iterations,256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch(GeneralSecurityException e) { throw new IllegalStateException("Password hashing unavailable",e); }
        finally { spec.clearPassword(); }
    }
    public boolean verifyPassword(String password) {
        if(password==null) return false;
        try {
            String[] parts=passwordHash.split("\\$");
            return parts.length==4 && parts[0].equals("pbkdf2") && MessageDigest.isEqual(
                Base64.getDecoder().decode(parts[3]),derive(password,Base64.getDecoder().decode(parts[2]),Integer.parseInt(parts[1])));
        } catch(IllegalArgumentException e) { return false; }
    }
    public Integer getUserId() { return userId; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getFullName() { return firstName+" "+lastName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getAddress() { return address; }
    public String getRole() { return role; }
    public boolean isPromotionSubscribed() { return promotionSubscribed; }
}
