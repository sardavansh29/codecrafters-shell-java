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
            reapJobs(jobs);
            System.out.print("$ ");

            String s=sc.nextLine();
            String originalCommand=s;
            String[] parts=parseInput(s);

            boolean background=false;
            if(parts[parts.length-1].equals("&")){
                background=true;
                parts=Arrays.copyOfRange(parts,0,parts.length-1);
            }

            String outputFile=null,errorFile=null;
            boolean appendMode=false,errorAppendMode=false;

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

            if(parts[0].equals("exit")) break;

            else if(parts[0].equals("jobs")){
                showJobs(jobs);
            }

            else if(parts[0].equals("echo")){
                StringBuilder output=new StringBuilder();

                for(int i=1;i<parts.length;i++){
                    if(i>1) output.append(" ");
                    output.append(parts[i]);
                }

                if(outputFile!=null){
                    if(appendMode){
                        Files.writeString(Path.of(outputFile),output+"\n",
                        StandardOpenOption.CREATE,StandardOpenOption.APPEND);
                    }
                    else Files.writeString(Path.of(outputFile),output+"\n");
                }
                else System.out.println(output);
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
                    if(result.equals("")) System.out.println(command+": not found");
                    else System.out.println(command+" is "+result);
                }
            }

            else if(parts[0].equals("pwd")){
                System.out.println(currentDirectory);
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

                    if(background) pb.inheritIO();

                    Process process=pb.start();

                    if(background){
                        System.out.println("["+jobCounter+"] "+process.pid());
                        jobs.add(new Job(jobCounter,process,originalCommand));
                        jobCounter++;
                    }
                    else{
                        process.getInputStream().transferTo(System.out);
                        process.getErrorStream().transferTo(System.out);
                        process.waitFor();
                    }
                }
            }
        }
    }

    public static void showJobs(ArrayList<Job> jobs){
        ArrayList<Job> remove=new ArrayList<>();

        for(int i=0;i<jobs.size();i++){
            Job job=jobs.get(i);

            char marker=' ';
            if(i==jobs.size()-1) marker='+';
            else if(i==jobs.size()-2) marker='-';

            if(job.process.isAlive()){
                System.out.printf("[%d]%c  %-24s%s\n",
                job.number,marker,"Running",job.command);
            }
            else{
                System.out.printf("[%d]%c  %-24s%s\n",
                job.number,marker,"Done",job.command.replace(" &",""));
                remove.add(job);
            }
        }

        jobs.removeAll(remove);
    }

    public static void reapJobs(ArrayList<Job> jobs){
        ArrayList<Job> remove=new ArrayList<>();

        for(int i=0;i<jobs.size();i++){
            Job job=jobs.get(i);

            if(!job.process.isAlive()){
                char marker=' ';
                if(i==jobs.size()-1) marker='+';
                else if(i==jobs.size()-2) marker='-';

                System.out.printf("[%d]%c  %-24s%s\n",
                job.number,marker,"Done",job.command.replace(" &",""));

                remove.add(job);
            }
        }

        jobs.removeAll(remove);
    }

    public static String findExecutable(String command,String[] folders){
        for(String folder:folders){
            File file=new File(folder+"/"+command);

            if(file.exists()&&file.canExecute()){
                return folder+"/"+command;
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

            if(ch==' '&&!insideSingleQuotes&&!insideDoubleQuotes){
                if(current.length()>0){
                    result.add(current.toString());
                    current.setLength(0);
                }
            }
            else if(ch=='\''){
                insideSingleQuotes=!insideSingleQuotes;
            }
            else if(ch=='"'){
                insideDoubleQuotes=!insideDoubleQuotes;
            }
            else{
                current.append(ch);
            }
        }

        if(current.length()>0) result.add(current.toString());

        return result.toArray(new String[0]);
    }
}