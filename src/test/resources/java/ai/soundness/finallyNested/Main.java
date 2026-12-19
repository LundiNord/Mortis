public class Main {
    static String s="";
    static void f(int k){
        try{
            try{
                if(k>0){
                    return;
                }
                s=s+"a";
            }finally{
                s=s+"b";
            }
        }finally{
            s=s+"c";
        }
        s=s+"d";
    }
    public static void main(String[] args) {
        f(args.length);
        if(s.equals("bc")){
            System.out.println("MARK1");
        }
        if(s.equals("abcd")){
            System.out.println("MARK2");
        }
    }
}
