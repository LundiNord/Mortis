public class Main {
    public static void main(String[] args) {
        java.util.List<Integer> l=new java.util.ArrayList<>();
        Runnable r=()->l.add(1);
        r.run();
        if(l.size()==1){
            System.out.println("MARK1");
        }
        if(!l.isEmpty()){
            System.out.println("MARK2");
        }
    }
}
