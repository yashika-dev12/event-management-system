package model;

public class UserTest {

	public static void main(String[] args) {
		// TODO Auto-generated method stub
		User user1 = new User(1, "Harshika",
                "harshika@gmail.com", "hello123", "PARTICIPANT");

        System.out.println(user1.getName());
        System.out.println(user1.getEmail());
        System.out.println(user1.getRole());

user1.setName("Harshika Dhir");

System.out.println("Updated Name: " + user1.getName());

	}

}
