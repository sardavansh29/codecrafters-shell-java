import java.util.Scanner;
import java.io.File;
public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String path = System.getenv("PATH");
        String[] folders = path.split(":");

        while(true){
            System.out.print("$ ");
            String s = sc.nextLine();
            
            boolean found = false;
            if ( s.equals("exit")){
                break;
            }
            else if ( s.startsWith("echo ")){
                String output = s.substring(5);
                System.out.println(output);
            }
            
            else if (s.startsWith("type ")){
                String command = s.substring(5);
                if (command.equals("echo")){
                    System.out.println("echo is a shell builtin");
                }
                else if (command.equals("exit")){
                    System.out.println("exit is a shell builtin");
                }
                else if (command.equals("type")){
                    System.out.println("type is a shell builtin");
                }
                else{
                    for ( String folder : folders){
                        String fullPath = folder + "/" + command;
                        File file = new File(fullPath);
                        if ( file.exists() && file.canExecute()){
                            System.out.println(command + " is " + fullPath);
                            found = true;
                            break;
                        }

                    }
                    if ( !found){
                        System.out.println(command + ": not found");
                    }
                }

            }
            else{
                System.out.println(s + ": command not found");
            }
            
            
        }
        
    }
}
