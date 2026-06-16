import java.util.Scanner;
import java.io.File;
public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String path = System.getenv("PATH");
        String[] folders = path.split(":");
        String currentDirectory = System.getProperty("user.dir");
        while(true){
            System.out.print("$ ");
            String s = sc.nextLine();
            String[] parts = s.split(" ");
            boolean found = false;
            if ( parts[0].equals("exit")){
                break;
            }
            else if ( parts[0].equals("echo")){
                String output = s.substring(5);
                System.out.println(output);
            }
            
            else if (parts[0].equals("type")){
                String command = parts[1];
                if (command.equals("echo")){
                    System.out.println("echo is a shell builtin");
                }
                else if (command.equals("exit")){
                    System.out.println("exit is a shell builtin");
                }
                else if (command.equals("type")){
                    System.out.println("type is a shell builtin");
                }
                else if ( command.equals("pwd")){
                    System.out.println("pwd is a shell builtin");
                }
                else if ( command.equals("cd")){
                    System.out.println("cd is a shell builtin");
                }
                else{
                    String result = findExecutable(command, folders);
                    if (result.equals("")){
                        System.out.println(command + ": not found");
                    }
                    else{
                        System.out.println(command + " is " + result);
                    }
                }

            }
            else if ( parts[0].equals("pwd")){
                System.out.println(currentDirectory);
            }
            else if ( parts[0].equals("cd")){
                String newPath = parts[1];
                File dir;
                if ( newPath.equals("~")){
                    dir = new File(System.getenv("HOME"));
                }
                
                else if ( newPath.startsWith("/")){
                    dir = new File(newPath);
                }
                else{
                    dir = new File(currentDirectory,newPath);
                }
                 
                if ( dir.exists() && dir.isDirectory()){
                    currentDirectory = dir.getCanonicalPath();
                }
                else{
                    System.out.println("cd: " + newPath + ": No such file or directory");
                }
            }
            else{
                String command = parts[0];
                String result = findExecutable(command, folders);
                if ( result.equals("")) {
                    System.out.println(command + ": not found");
                }
                else{
                    ProcessBuilder pb = new ProcessBuilder(parts);
                    pb.directory(new File(currentDirectory));
                    Process process = pb.start();
                    process.getInputStream().transferTo(System.out);
                    process.waitFor();
                }
            }
            
            
        }
        
    }
    public static String findExecutable(String command,String[] folders){
        String fullPath;
        for ( String folder : folders){
            fullPath = folder + "/" + command;
            File file = new File(fullPath);
            if ( file.exists() && file.canExecute()){
                return fullPath;
            }

        }
        return "";
    }
}
