/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

/**
 *
 * @author CETAH
 */
public class UserSession {
     private static String userId;
    public static void setUserId(String id) { userId = id; }
    public static String getUserId() { return userId; }
    private UserSession() {}
}
