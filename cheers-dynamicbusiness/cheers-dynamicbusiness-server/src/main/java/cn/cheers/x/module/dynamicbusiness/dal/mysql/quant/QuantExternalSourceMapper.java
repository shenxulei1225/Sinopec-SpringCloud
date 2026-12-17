package cn.cheers.x.module.dynamicbusiness.dal.mysql.quant;

import cn.cheers.x.framework.mybatis.core.mapper.BaseMapperX;
import cn.cheers.x.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.quant.QuantExternalSourceDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 量化选股外部数据源。
 * 只读写本表。不读邮箱账号，不读证券和财报。
 */
@Mapper
public interface QuantExternalSourceMapper extends BaseMapperX<QuantExternalSourceDO> {

    default List<QuantExternalSourceDO> selectListOrderById() {
        return selectList(new LambdaQueryWrapperX<QuantExternalSourceDO>()
                .orderByAsc(QuantExternalSourceDO::getId));
    }

    default QuantExternalSourceDO selectByName(String name) {
        return selectOne(new LambdaQueryWrapperX<QuantExternalSourceDO>()
                .eq(QuantExternalSourceDO::getName, name));
    }
}
