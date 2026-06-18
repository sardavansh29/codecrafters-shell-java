import java.io.*;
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

    static String[] folders;

    public static void main(String[] args)throws Exception{
        Scanner sc=new Scanner(System.in);
        folders=System.getenv("PATH").split(":");
        String currentDirectory=System.getProperty("user.dir");
        ArrayList<Job> jobs=new ArrayList<>();

        while(true){
            reapJobs(jobs);
            System.out.print("$ ");
            String s=sc.nextLine();
            String originalCommand=s;
            String[] parts=parseInput(s);

            if(parts.length==0) continue;

            int pipeIndex=-1;
            for(int i=0;i<parts.length;i++){
                if(parts[i].equals("|")){
                    pipeIndex=i;
                    break;
                }
            }

            if(pipeIndex!=-1){
                String[] left=Arrays.copyOfRange(parts,0,pipeIndex);
                String[] right=Arrays.copyOfRange(parts,pipeIndex+1,parts.length);

                if(isBuiltin(left[0])||isBuiltin(right[0])){
                    String output;

                    if(isBuiltin(left[0])){
                        output=runBuiltin(left,currentDirectory);
                    }
                    else{
                        Process p=new ProcessBuilder(left).start();
                        output=new String(p.getInputStream().readAllBytes());
                        p.waitFor();
                    }

                    if(isBuiltin(right[0])){
                        System.out.print(runBuiltin(right,currentDirectory));
                    }
                    else{
                        Process p=new ProcessBuilder(right).start();
                        p.getOutputStream().write(output.getBytes());
                        p.getOutputStream().close();
                        p.getInputStream().transferTo(System.out);
                        p.waitFor();
                    }
                }
                else{
                    ProcessBuilder p1=new ProcessBuilder(left);
                    ProcessBuilder p2=new ProcessBuilder(right);

                    p1.directory(new File(currentDirectory));
                    p2.directory(new File(currentDirectory));

                    ArrayList<ProcessBuilder> builders=new ArrayList<>();
                    builders.add(p1);
                    builders.add(p2);

                    List<Process> processes=ProcessBuilder.startPipeline(builders);

                    processes.get(processes.size()-1).getInputStream().transferTo(System.out);

                    for(Process p:processes){
                        p.waitFor();
                    }
                }
                continue;
            }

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
                String output=runBuiltin(parts,currentDirectory);

                if(outputFile!=null){
                    if(appendMode){
                        Files.writeString(Path.of(outputFile),output,StandardOpenOption.CREATE,StandardOpenOption.APPEND);
                    }
                    else Files.writeString(Path.of(outputFile),output);
                }
                else System.out.print(output);

                if(errorFile!=null){
                    Files.writeString(Path.of(errorFile),"",StandardOpenOption.CREATE);
                }
            }

            else if(parts[0].equals("type")){
                System.out.print(runBuiltin(parts,currentDirectory));
            }

            else if(parts[0].equals("pwd")){
                System.out.println(currentDirectory);
            }

            else if(parts[0].equals("cd")){
                File dir;

                if(parts.length<2||parts[1].equals("~")){
                    dir=new File(System.getenv("HOME"));
                }
                else if(parts[1].startsWith("/")){
                    dir=new File(parts[1]);
                }
                else{
                    dir=new File(currentDirectory,parts[1]);
                }

                if(dir.exists()&&dir.isDirectory()){
                    currentDirectory=dir.getCanonicalPath();
                }
                else{
                    System.out.println("cd: "+parts[1]+": No such file or directory");
                }
            }

            else{
                String result=findExecutable(parts[0],folders);

                if(result.equals("")){
                    System.out.println(parts[0]+": not found");
                }
                else{
                    ProcessBuilder pb=new ProcessBuilder(parts);
                    pb.directory(new File(currentDirectory));

                    if(outputFile!=null){
                        if(appendMode) pb.redirectOutput(ProcessBuilder.Redirect.appendTo(new File(outputFile)));
                        else pb.redirectOutput(new File(outputFile));
                    }

                    if(errorFile!=null){
                        if(errorAppendMode) pb.redirectError(ProcessBuilder.Redirect.appendTo(new File(errorFile)));
                        else pb.redirectError(new File(errorFile));
                    }

                    if(background) pb.inheritIO();

                    Process process=pb.start();

                    if(background){
                        int jobNumber=getNextJobNumber(jobs);
                        System.out.println("["+jobNumber+"] "+process.pid());
                        jobs.add(new Job(jobNumber,process,originalCommand));
                    }
                    else{
                        if(outputFile==null){
                            process.getInputStream().transferTo(System.out);
                        }
                        if(errorFile==null){
                            process.getErrorStream().transferTo(System.out);
                        }
                        process.waitFor();
                    }
                }
            }
        }
    }

    public static boolean isBuiltin(String s){
        return s.equals("echo")||s.equals("type")||s.equals("pwd")||s.equals("jobs")||s.equals("cd")||s.equals("exit");
    }

    public static String runBuiltin(String[] parts,String currentDirectory){
        if(parts[0].equals("echo")){
            StringBuilder output=new StringBuilder();

            for(int i=1;i<parts.length;i++){
                if(i>1) output.append(" ");
                output.append(parts[i]);
            }

            return output+"\n";
        }

        if(parts[0].equals("pwd")){
            return currentDirectory+"\n";
        }

        if(parts[0].equals("type")){
            String command=parts[1];

            if(isBuiltin(command)){
                return command+" is a shell builtin\n";
            }

            String result=findExecutable(command,folders);

            if(result.equals("")) return command+": not found\n";

            return command+" is "+result+"\n";
        }

        return "";
    }

    public static int getNextJobNumber(ArrayList<Job> jobs){
        int num=1;

        while(true){
            boolean found=false;

            for(Job job:jobs){
                if(job.number==num) found=true;
            }

            if(!found) return num;
            num++;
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
                System.out.printf("[%d]%c  %-24s%s\n",job.number,marker,"Running",job.command);
            }
            else{
                System.out.printf("[%d]%c  %-24s%s\n",job.number,marker,"Done",job.command.replace(" &",""));
                remove.add(job);
            }
        }

        jobs.removeAll(remove);
    }

    public static void reapJobs(ArrayList<Job> jobs){
        ArrayList<Job> remove=new ArrayList<>();

        for(Job job:jobs){
            if(!job.process.isAlive()){
                System.out.printf("[%d]+  %-24s%s\n",job.number,"Done",job.command.replace(" &",""));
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
        boolean sq=false,dq=false;
        StringBuilder current=new StringBuilder();
        ArrayList<String> result=new ArrayList<>();

        for(int i=0;i<input.length();i++){
            char ch=input.charAt(i);

            if(ch=='\\'){
                if(i+1<input.length()){
                    if(!sq){
                        current.append(input.charAt(i+1));
                        i++;
                    }
                    else current.append(ch);
                }
            }
            else if(ch=='\''&&!dq){
                sq=!sq;
            }
            else if(ch=='"'&&!sq){
                dq=!dq;
            }
            else if(ch==' '&&!sq&&!dq){
                if(current.length()>0){
                    result.add(current.toString());
                    current.setLength(0);
                }
            }
            else current.append(ch);
        }

        if(current.length()>0){
            result.add(current.toString());
        }

        return result.toArray(new String[0]);
    }
}