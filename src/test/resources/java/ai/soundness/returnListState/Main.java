public class Main {
    static boolean add(java.util.List<Integer> l,int k){
        if(k>0){
            l.add(k);
            return true;
        }
        return false;
    }
    public static void main(String[] args) {
        java.util.List<Integer> l=new java.util.ArrayList<>();
        add(l,args.length);
        if(l.size()==1){
            System.out.println("MARK1");
        }
        if(l.isEmpty()){
            System.out.println("MARK2");
        }
    }
}
