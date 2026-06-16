import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        while(true){
            System.out.print("$ ");
            String s = sc.nextLine();
            if ( s.equals("exit")){
                break;
            }
            if ( s.startsWith("echo ")){
                String output = s.substring(5);
                System.out.println(output);
            }
            if (s.startsWith("type ")){
                if (s.substring(5).equals("echo")){
                    System.out.print("echo is a shell builtin");
                }
                if (s.substring(5).equals("exit")){
                    System.out.print("exit is a shell builtin");
                }
                else{
                    System.out.println(s.substring(5) + ": not found");
                }
            }
            else{
                System.out.println(s + ": command not found");
            }
            
        }
        
    }
}
