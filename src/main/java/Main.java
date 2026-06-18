import java.io.File;
import java.util.*;
import java.nio.file.*;

public class Main{

    static class Job{
        int number;
        Process process;
        String command;

        Job(int number,Process process,String command){
            this.number=number;
            this.process=process;
            this.command=command;
        }
    }

    public static void main(String[] args)throws Exception{
        Scanner sc=new Scanner(System.in);

        String path=System.getenv("PATH");
        String[] folders=path.split(":");
        String currentDirectory=System.getProperty("user.dir");

        int jobCounter=1;
        ArrayList<Job> jobs=new ArrayList<>();

        while(true){

            System.out.print("$ ");

            String s=sc.nextLine();
            String originalCommand=s;

            String[] parts=parseInput(s);

            boolean background=false;

            if(parts[parts.length-1].equals("&")){
                background=true;
                parts=Arrays.copyOfRange(parts,0,parts.length-1);
            }

            String outputFile=null;
            String errorFile=null;
            boolean appendMode=false;
            boolean errorAppendMode=false;

            for(int i=0;i<parts.length;i++){

                if(parts[i].equals(">")||parts[i].equals("1>")){
                    outputFile=parts[i+1];
                    parts=Arrays.copyOfRange(parts,0,i);
                    break;
                }

                else if(parts[i].equals(">>")||parts[i].equals("1>>")){
                    outputFile=parts[i+1];
                    appendMode=true;
                    parts=Arrays.copyOfRange(parts,0,i);
                    break;
                }

                else if(parts[i].equals("2>")){
                    errorFile=parts[i+1];
                    parts=Arrays.copyOfRange(parts,0,i);
                    break;
                }

                else if(parts[i].equals("2>>")){
                    errorFile=parts[i+1];
                    errorAppendMode=true;
                    parts=Arrays.copyOfRange(parts,0,i);
                    break;
                }
            }

            if(parts[0].equals("exit")){
                break;
            }

            else if(parts[0].equals("echo")){

                StringBuilder output=new StringBuilder();

                for(int i=1;i<parts.length;i++){
                    if(i>1) output.append(" ");
                    output.append(parts[i]);
                }

                if(outputFile!=null){

                    if(appendMode){
                        Files.writeString(
                            Path.of(outputFile),
                            output+"\n",
                            StandardOpenOption.CREATE,
                            StandardOpenOption.APPEND
                        );
                    }

                    else{
                        Files.writeString(Path.of(outputFile),output+"\n");
                    }
                }

                else{
                    System.out.println(output);
                }

                if(errorFile!=null){

                    if(errorAppendMode){
                        Files.writeString(
                            Path.of(errorFile),
                            "",
                            StandardOpenOption.CREATE,
                            StandardOpenOption.APPEND
                        );
                    }

                    else{
                        Files.writeString(Path.of(errorFile),"");
                    }
                }
            }


            else if(parts[0].equals("type")){

                String command=parts[1];

                if(command.equals("echo")||
                   command.equals("exit")||
                   command.equals("type")||
                   command.equals("pwd")||
                   command.equals("cd")||
                   command.equals("jobs")){

                    System.out.println(command+" is a shell builtin");
                }

                else{

                    String result=findExecutable(command,folders);

                    if(result.equals("")){
                        System.out.println(command+": not found");
                    }

                    else{
                        System.out.println(command+" is "+result);
                    }
                }
            }


            else if(parts[0].equals("jobs")){

                for(Job job:jobs){

                    if(job.process.isAlive()){

                        System.out.printf(
                            "[%d]+  %-24s%s\n",
                            job.number,
                            "Running",
                            job.command
                        );
                    }
                }
            }


            else if(parts[0].equals("pwd")){
                System.out.println(currentDirectory);
            }


            else if(parts[0].equals("cd")){

                String newPath=parts[1];
                File dir;

                if(newPath.equals("~")){
                    dir=new File(System.getenv("HOME"));
                }

                else if(newPath.startsWith("/")){
                    dir=new File(newPath);
                }

                else{
                    dir=new File(currentDirectory,newPath);
                }

                if(dir.exists()&&dir.isDirectory()){
                    currentDirectory=dir.getCanonicalPath();
                }

                else{
                    System.out.println(
                        "cd: "+newPath+": No such file or directory"
                    );
                }
            }


            else{

                String command=parts[0];
                String result=findExecutable(command,folders);

                if(result.equals("")){

                    System.out.println(command+": not found");

                }

                else{

                    ProcessBuilder pb=new ProcessBuilder(parts);

                    pb.directory(new File(currentDirectory));


                    if(outputFile!=null){

                        if(appendMode){

                            pb.redirectOutput(
                                ProcessBuilder.Redirect.appendTo(
                                    new File(outputFile)
                                )
                            );

                        }

                        else{
                            pb.redirectOutput(new File(outputFile));
                        }
                    }


                    if(errorFile!=null){

                        if(errorAppendMode){

                            pb.redirectError(
                                ProcessBuilder.Redirect.appendTo(
                                    new File(errorFile)
                                )
                            );

                        }

                        else{
                            pb.redirectError(new File(errorFile));
                        }
                    }


                    if(background){
                        pb.inheritIO();
                    }


                    Process process=pb.start();


                    if(background){

                        System.out.println(
                            "["+jobCounter+"] "+process.pid()
                        );

                        jobs.add(
                            new Job(
                                jobCounter,
                                process,
                                originalCommand
                            )
                        );

                        jobCounter++;
                    }

                    else{

                        if(outputFile==null){
                            process.getInputStream()
                                   .transferTo(System.out);
                        }

                        if(errorFile==null){
                            process.getErrorStream()
                                   .transferTo(System.out);
                        }

                        process.waitFor();

                    }
                }
            }
        }
    }


    public static String findExecutable(String command,String[] folders){

        for(String folder:folders){

            String fullPath=folder+"/"+command;

            File file=new File(fullPath);

            if(file.exists()&&file.canExecute()){
                return fullPath;
            }
        }

        return "";
    }


    public static String[] parseInput(String input){

        boolean insideSingleQuotes=false;
        boolean insideDoubleQuotes=false;

        StringBuilder current=new StringBuilder();

        ArrayList<String> result=new ArrayList<>();

        for(int i=0;i<input.length();i++){

            char ch=input.charAt(i);


            if(ch=='\\'&&insideDoubleQuotes){

                if(i+1<input.length()){

                    char next=input.charAt(i+1);

                    if(next=='"'||next=='\\'){

                        current.append(next);
                        i++;
                    }

                    else{
                        current.append(ch);
                    }
                }
            }


            else if(ch=='\\'&&!insideDoubleQuotes&&!insideSingleQuotes){

                if(i+1<input.length()){

                    current.append(input.charAt(i+1));
                    i++;
                }
            }


            else if(ch=='\''&&!insideDoubleQuotes){

                insideSingleQuotes=!insideSingleQuotes;
            }


            else if(ch=='"'&&!insideSingleQuotes){

                insideDoubleQuotes=!insideDoubleQuotes;
            }


            else if(ch==' '&&!insideSingleQuotes&&!insideDoubleQuotes){

                if(current.length()>0){

                    result.add(current.toString());

                    current.setLength(0);
                }
            }


            else{
                current.append(ch);
            }
        }


        if(current.length()>0){
            result.add(current.toString());
        }

        return result.toArray(new String[0]);
    }
}